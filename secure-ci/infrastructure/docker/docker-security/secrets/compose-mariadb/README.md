# Example: MariaDB

In this example we run a MariaDB database server in a container and
access it with a `mysql` client which is installed **locally** on the
host.

## Docker Compose File

This `docker-compose.yml` file defines a single service: `mariadb`.
It also creates a persistent volume so the database data isn't lost when
the container is removed.

```yaml
services:
  mariadb:
    image: mariadb:13.0.2
    container_name: mariadb
    environment:
      MARIADB_ROOT_PASSWORD: root66
      MARIADB_DATABASE: testdb
      MARIADB_USER: student
      MARIADB_PASSWORD: student
    ports:
      - "3306:3306"
    volumes:
      - mariadb_data:/var/lib/mysql
    healthcheck:
      test: ["CMD", "healthcheck.sh", "--connect", "--innodb_initialized"]
      interval: 5s
      timeout: 5s
      retries: 10

volumes:
  mariadb_data:
```

## Run the Database Server

From the project directory, we start the database server in the
background:

```bash
$ docker compose up -d --wait
 Container mariadb Healthy

$ docker compose ps
NAME      IMAGE            COMMAND                  SERVICE   CREATED          STATUS                    PORTS
mariadb   mariadb:13.0.2   "docker-entrypoint.s…"   mariadb   12 seconds ago   Up 11 seconds (healthy)   0.0.0.0:3306->3306/tcp
```

## Connect with the mysql Client

```bash
$ mysql -h 127.0.0.1 -P 3306 -u student -p testdb
Enter password: student
MariaDB [testdb]>
```
Now we can work with the `testdb` database:

```sql
MariaDB [testdb]> CREATE TABLE user
(
	id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	firstname VARCHAR(255) NOT NULL,
	lastname VARCHAR(255) NOT NULL,
	username VARCHAR(255) NOT NULL,
	password VARCHAR(255) NOT NULL
) ENGINE = INNODB;

MariaDB [testdb]> INSERT INTO user (firstname, lastname, username, password) VALUES ('Homer', 'Simpson', 'homer', '2aaab795b3836904f82efc6ca2285d927aed75206214e1da383418eb90c9052f');
MariaDB [testdb]> INSERT INTO user (firstname, lastname, username, password) VALUES ('Bart', 'Simpson', 'bart', '9551dadbf76a27457946e70d1aebebe2132f8d3bce6378d216c11853524dd3a6');
MariaDB [testdb]> INSERT INTO user (firstname, lastname, username, password) VALUES ('Lisa', 'Simpson', 'lisa', 'd84fe7e07bedb227cffff10009151d96fc944f6a1bd37cff60e8e4626a1eb1c3');

MariaDB [testdb]> SELECT * FROM user;
+----+-----------+----------+----------+------------------------------------------------------------------+
| id | firstname | lastname | username | password                                                         |
+----+-----------+----------+----------+------------------------------------------------------------------+
|  1 | Homer     | Simpson  | homer    | 2aaab795b3836904f82efc6ca2285d927aed75206214e1da383418eb90c9052f |
|  2 | Bart      | Simpson  | bart     | 9551dadbf76a27457946e70d1aebebe2132f8d3bce6378d216c11853524dd3a6 |
|  3 | Lisa      | Simpson  | lisa     | d84fe7e07bedb227cffff10009151d96fc944f6a1bd37cff60e8e4626a1eb1c3 |
+----+-----------+----------+----------+------------------------------------------------------------------+
3 rows in set (0.00 sec)

MariaDB [testdb]> exit
```

## Security Issues

This example is easy to understand, but it should **not be used in
production**, because the passwords are written directly into the
`docker-compose.yml` file:

```yaml
    environment:
      MARIADB_ROOT_PASSWORD: root66
      MARIADB_PASSWORD: student
```

### Passwords in the Git Repository

The `docker-compose.yml` file is usually stored in a Git repository.
Everyone who can read the repository knows the passwords. This also
includes all clones, forks, backups, and CI servers.

It doesn't help to remove a password later, because it remains in the
**Git history**. The option `-S` finds all commits which added or removed
the given text:

```bash
$ git log --oneline -p -S root66 -- docker-compose.yml
7fc6e6d Removed password.
-MARIADB_ROOT_PASSWORD: root66
2ceca49 Added database.
+MARIADB_ROOT_PASSWORD: root66
```

A password that has been pushed to a repository must be considered as
**compromised** and has to be changed.


### Passwords in the Container Configuration

Docker stores the environment variables in the configuration of the
container. Everyone who can access the Docker daemon can read them:

```bash
$ docker inspect mariadb | grep PASSWORD
    "MARIADB_PASSWORD=student",
    "MARIADB_ROOT_PASSWORD=root66",
```

This is also the case if the passwords are moved from the
`docker-compose.yml` file to an `.env` file.

### Passwords in the Environment of Processes

Commands which are started using `docker compose exec` get the
environment variables as well:

```bash
$ docker compose exec mariadb env | grep PASSWORD
MARIADB_PASSWORD=student
MARIADB_ROOT_PASSWORD=root66
```

In general, environment variables are inherited by child processes. They
often end up in log files, error reports, or debug output.


### Same Passwords Everywhere

Everyone who uses this file starts a database with the same passwords.
Therefore, the same passwords are often used for development, test, and
production. A leak in one environment affects all the others.

Changing a password is also difficult: the file must be modified and
committed, which stores the new password in the Git history again. In
addition, the variables are only used when the database is initialized
with an empty volume. Changing them has **no effect on an existing
database**.


### Weak Passwords and an Open Port

Two other problems make the situation even worse:

* The passwords `root66` and `student` are short and **easy to guess**.

* The port mapping `"3306:3306"` publishes the database on **all network
    interfaces** of the host, and the image allows the user `root` to log
    in from any host (`root@%`). If no firewall blocks the port, everyone
    in the network who knows the password has full access to the database:

    ```bash
    $ mysql -h <ip-address-of-the-host> -u root -p
    ```

### How to Do It Better

* Keep passwords out of the `docker-compose.yml` file and out of the Git
    repository.

* Pass passwords as **secrets** (files) instead of environment variables.

* Generate long random passwords, and use different ones for each
    environment.

* Publish the port only on the local host: `"127.0.0.1:3306:3306"`

These measures are implemented in the example
[compose-mariadb-secure](../compose-mariadb-secure/README.md).


## Clean Up the Scene

To clean up the container created by Docker Compose, run the following
command:

```bash
$ docker compose down

$ docker container ls -a
CONTAINER ID   IMAGE            COMMAND   CREATED      STATUS                  PORTS     NAMES
```

The `docker compose down` command stops the services defined in
`docker-compose.yml` and removes their containers and the network. It
**does not remove the image and the volume**:

```bash
$ docker image ls
REPOSITORY   TAG       IMAGE ID       CREATED       SIZE
mariadb      13.0.2    ...

$ docker volume ls
DRIVER    VOLUME NAME
local     compose-mariadb_mariadb_data
```

Docker Compose prefixes the volume name with the project name, which is
the name of the project directory by default.

To also remove the volume (and therefore **all database data**), we use
the `-v` option:

```bash
$ docker compose down -v
```


## References
* [Docker Compose Quickstart](https://docs.docker.com/compose/gettingstarted/)
* [Docker Compose: Control startup order](https://docs.docker.com/compose/how-tos/startup-order/)
* [DockerHub: mariadb](https://hub.docker.com/_/mariadb)
* [OWASP: Secrets Management Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Secrets_Management_Cheat_Sheet.html)

*Egon Teiniker, 2025-2026, GPL v3.0*
