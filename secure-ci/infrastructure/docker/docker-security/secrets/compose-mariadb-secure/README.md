# Example: MariaDB with Compose Secrets

This example is the improved version of
[compose-mariadb](../compose-mariadb/README.md). The database is the same, but
the passwords are passed to the container as **secrets** instead of environment
variables.


## The Problem

In the original example, the passwords are part of `docker-compose.yml`:

```yaml
    environment:
      MARIADB_ROOT_PASSWORD: root66
      MARIADB_PASSWORD: student
```

This has several disadvantages:

* The passwords are stored in the **Git repository**. They remain in its
    history, even if we remove them later.

* The passwords are visible in the **container configuration**:

    ```bash
    $ docker inspect mariadb | grep PASSWORD
        "MARIADB_PASSWORD=student",
        "MARIADB_ROOT_PASSWORD=root66",
    ```

* Environment variables are inherited by child processes and often end up in
    log files and error reports.

Moving the passwords into an `.env` file only solves the first problem. They
are still visible using `docker inspect`.


## Docker Compose File

```yaml
services:
  mariadb:
    image: mariadb:13.0.2
    container_name: mariadb-secure
    environment:
      MARIADB_ROOT_PASSWORD_FILE: /run/secrets/db_root_password
      MARIADB_DATABASE: testdb
      MARIADB_USER: student
      MARIADB_PASSWORD_FILE: /run/secrets/db_password
    secrets:
      - db_root_password
      - db_password
    ports:
      - "127.0.0.1:3306:3306"
    volumes:
      - mariadb_data:/var/lib/mysql
    security_opt:
      - no-new-privileges:true
    healthcheck:
      test: ["CMD", "healthcheck.sh", "--connect", "--innodb_initialized"]
      interval: 5s
      timeout: 5s
      retries: 10

secrets:
  db_root_password:
    file: ./secrets/db_root_password.txt
  db_password:
    file: ./secrets/db_password.txt

volumes:
  mariadb_data:
```

We changed the following parts:

* **Top-level `secrets`**: Defines the secrets and the files on the host that
    contain the values.

* **`secrets` of the service**: Gives the service access to the secrets. Docker
    mounts each of them as a file into the directory `/run/secrets`. Other
    services can't access a secret unless they list it too.

* **Variables with the suffix `_FILE`**: They contain the **path** of a file
    instead of the password. The start script of the image reads the files.
    This is a feature of the image, not of Docker. Many official images
    support it, but we have to check the documentation of each image.

* **Port mapping with `127.0.0.1`**: The database can be accessed only from
    the local host. With `"3306:3306"`, it would be accessible from the
    network.

* **`no-new-privileges`**: Processes in the container can't gain additional
    privileges.


## Create the Secrets

We generate random passwords and store them in the directory `secrets`:

```bash
$ mkdir -m 700 secrets

$ (umask 077; openssl rand -base64 24 > secrets/db_root_password.txt)

$ (umask 077; openssl rand -base64 24 > secrets/db_password.txt)

$ ls -l secrets
-rw------- 1 student student 33 Dec 17 11:39 db_password.txt
-rw------- 1 student student 33 Dec 17 11:39 db_root_password.txt
```

* `mkdir -m 700`: Only the owner can access the directory.

* `umask 077`: Only the owner can read and write the new files. The
    parentheses start a subshell, so the setting doesn't affect the current
    shell.

* `openssl rand -base64 24`: Generates 24 random bytes and encodes them as
    text. The password doesn't appear in the shell history.

The directory is listed in `.gitignore`. Before the first commit, we check
that Git really ignores it:

```bash
$ git check-ignore secrets/db_password.txt
secrets/db_password.txt
```


## Run the Database Server

If the original example is still running, stop it first, because both use
port 3306.

```bash
$ docker compose up -d --wait
 Container mariadb-secure Healthy
```

If the secret files are missing, the container doesn't start:

```
invalid mount config for type "bind": bind source path does not exist
```


## Verify the Protection

The container configuration contains only the paths:

```bash
$ docker inspect mariadb-secure | grep PASSWORD
    "MARIADB_ROOT_PASSWORD_FILE=/run/secrets/db_root_password",
    "MARIADB_PASSWORD_FILE=/run/secrets/db_password",
```

The files in the container have the same owner and permissions as on the host:

```bash
$ docker compose exec mariadb ls -l /run/secrets
-rw------- 1 1000 1000 33 Dec 17 10:39 db_password
-rw------- 1 1000 1000 33 Dec 17 10:39 db_root_password
```

The start script reads the files as root and then starts the server as the user
`mysql`. Therefore, the server process itself **can't read the secrets**:

```bash
$ docker compose exec -u mysql mariadb cat /run/secrets/db_password
cat: /run/secrets/db_password: Permission denied
```

**Note**: This works because the container starts as root. If an image runs as
a non-root user from the beginning, this user must be able to read the files,
see [Secure User Mapping](../../user-mapping/README.md).


## Connect with the mysql Client

The client should not leak the password either. With `-pstudent`, it would
appear in the shell history and the process list. We have two alternatives.

**Interactive**: Enter the password when prompted:

```bash
$ mysql -h 127.0.0.1 -u student -p testdb
Enter password:
```

**Option file**: For scripts, we create a file that only we can read:

```bash
$ (umask 077; cat > secrets/client.cnf <<END
[client]
host=127.0.0.1
user=student
password=$(cat secrets/db_password.txt)
END
)

$ mysql --defaults-extra-file=secrets/client.cnf testdb \
    -e "SELECT CURRENT_USER()"
+----------------+
| CURRENT_USER() |
+----------------+
| student@%      |
+----------------+
```

The option `--defaults-extra-file` must be the **first** option.


## Change a Password

The image uses the passwords only when the database is **initialized**, that
is, when the volume is empty. If we only change the file, the old password
remains valid.

To change a password without losing data, we have to update the database and
the secret file:

```bash
# Generate a new password
$ (umask 077; openssl rand -base64 24 > secrets/db_password_new.txt)

# Change the password in the database
$ docker compose exec -T mariadb \
    sh -c 'mariadb -u root -p"$(cat /run/secrets/db_root_password)"' <<END
ALTER USER 'student'@'%' IDENTIFIED BY '$(cat secrets/db_password_new.txt)';
END

# Replace the secret file and recreate the container
$ mv secrets/db_password_new.txt secrets/db_password.txt

$ docker compose up -d --force-recreate --wait
```

After that, `secrets/client.cnf` must be created again.


## Remaining Risks

* The secret files are **not encrypted**. Compose secrets are simple bind
    mounts, so root and all members of the `docker` group can read them.

* There is no access log, no expiration, and no automatic change of passwords.
    If this is needed, use a secret manager such as
    [HashiCorp Vault](https://developer.hashicorp.com/vault).

* In a CI pipeline, the secret files should be created from the secret store
    of the CI server and deleted after the job.

* Passwords that have ever been committed to Git are compromised. They must be
    changed. It is not sufficient to remove them from the file.

* Applications should never use the root account of the database.


## Clean Up

```bash
# Remove the container and the network
$ docker compose down

# Also remove the volume with all database data
$ docker compose down -v

# Remove the secrets
$ rm -r secrets
```

If we delete the secrets but keep the volume, we can't log in anymore.


## References

* [Docker Compose: Secrets](https://docs.docker.com/compose/how-tos/use-secrets/)
* [DockerHub: mariadb](https://hub.docker.com/_/mariadb)
* [MariaDB: Option Files](https://mariadb.com/docs/server/server-management/install-and-upgrade-mariadb/configuring-mariadb/configuring-mariadb-with-option-files)
* [OWASP Docker Security - Top 10](../../introduction/OWASP-Docker-Security-Top10.md)
* [OWASP: Secrets Management Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Secrets_Management_Cheat_Sheet.html)

*Egon Teiniker, 2025-2026, GPL v3.0*
