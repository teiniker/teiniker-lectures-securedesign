# Secure User Mapping

This tutorial explains the first control of the
[OWASP Docker Security - Top 10](../introduction/OWASP-Docker-Security-Top10.md):
**D01 - Secure User Mapping**.

By default, applications in containers run as `root`. We will see why this is
a problem, and how to solve it in three ways:

* Run the application as a **non-root user**.
* Map the root user of the container to an unprivileged user of the host by
    using **user namespaces**.
* Run the complete Docker daemon without root privileges (**rootless mode**).


## User Ids in Containers

The Linux kernel identifies users by **numeric ids (UIDs)**, not by names. The
names are only looked up in the file `/etc/passwd`. The host and every
container have their own `/etc/passwd`, but they share the same kernel.

By default, Docker doesn't translate UIDs. Therefore:

* UID 0 in the container is **the same user** as UID 0 (root) on the host.
* UID 1000 in the container is the same user as UID 1000 on the host, even if
    the user names are different.


## Step 1: Analyze the Default Behavior

We start a container and check the user from inside the container:

```bash
$ docker run -d --name demo alpine:3.25 sleep 600

$ docker exec demo id -u
0
```

Now we check the same process from the host:

```bash
$ ps -o user,uid,args -p $(docker inspect -f '{{.State.Pid}}' demo)
USER       UID COMMAND
root         0 sleep 600
```

The process runs as root **on the host**. The file `uid_map` shows how UIDs
are mapped:

```bash
$ docker exec demo cat /proc/self/uid_map
         0          0 4294967295
```

The three columns are:
1. First UID inside the container
2. First UID on the host
3. Number of mapped UIDs

Here, all UIDs are mapped to themselves, so there is no real mapping.

```bash
$ docker rm -f demo
```


## Step 2: See Why This Is a Problem

The file `/etc/shadow` contains the password hashes of the host. A normal user
can't read it:

```bash
$ wc -l /etc/shadow
wc: /etc/shadow: Permission denied
```

But root in a container can, if the file is mounted into the container:

```bash
$ docker run --rm -v /etc/shadow:/shadow:ro alpine:3.25 wc -l /shadow
39 /shadow
```

With a non-root user, the access is denied:

```bash
$ docker run --rm --user 10001:10001 -v /etc/shadow:/shadow:ro \
    alpine:3.25 wc -l /shadow
wc: /shadow: Permission denied
```

We can learn two things from this experiment:

* If an attacker breaks out of a container that runs as root, they are
    **root on the host**. Capabilities, seccomp, and AppArmor make this more
    difficult, but they are only additional layers of protection.

* Every user who is allowed to start containers can get root access to the
    host. Membership in the `docker` group is **equivalent to root access**.


## Step 3: Run the Application as a Non-Root User

This is the most important measure. It is simple and works on every host.

### Set the User in the Dockerfile

Create the following `Dockerfile` in an empty directory:

```Dockerfile
FROM alpine:3.25

# Create a system group and a system user without password and home directory
RUN addgroup -S -g 10001 app \
    && adduser -S -D -H -u 10001 -G app app

# The user is only allowed to write into this directory
RUN mkdir /data && chown app:app /data
WORKDIR /data

# All following instructions and the application use this user
USER app

CMD ["sh", "-c", "id; touch /data/test && echo OK; touch /etc/test"]
```

```bash
$ docker build -t user-demo .

$ docker run --rm user-demo
uid=10001(app) gid=10001(app) groups=10001(app),10001(app)
OK
touch: /etc/test: Permission denied
```

The application can write into its own directory, but it can't modify the
system files of the container.

Recommendations:

* Place `USER` **after** all instructions that need root privileges, such as
    installing packages.
* Use a high UID that **doesn't exist on the host**. Otherwise, the process
    has the privileges of an existing host user after a breakout.
* The application files should belong to root and should not be writable for
    the user of the application.
* The commands depend on the distribution. Debian and Ubuntu images use
    `groupadd` and `useradd` instead of the Alpine commands shown here.
* Images based on `scratch` have no `/etc/passwd`. Use numeric ids there, see
    [docker-cxx-secure](../image-analysis/docker-cxx-secure/README.md).

### Set the User at Startup

The user can also be set when the container is started, for example if we can't
change the image:

```bash
$ docker run --rm --user 10001:10001 alpine:3.25 id
uid=10001 gid=10001 groups=10001
```

In a `compose.yaml` file, we use the property `user`:

```yaml
services:
  demo:
    image: alpine:3.25
    user: "10001:10001"
    command: id
```

**Note**: `USER` in a `Dockerfile` is only a default value. Everyone who can
start the container can override it with `--user root`.


## Step 4: Access Files on the Host

Non-root users often cause permission problems with bind mounts, because the
UIDs on the host and in the container must match.

A file created by root in the container belongs to root on the host:

```bash
$ mkdir data

$ docker run --rm -v ./data:/data alpine:3.25 touch /data/root.txt

$ ls -ln data
-rw-r--r-- 1 0 0 0 Dec 17 11:14 root.txt
```

With a UID that has no access to the directory, writing fails:

```bash
$ docker run --rm --user 10001:10001 -v ./data:/data \
    alpine:3.25 touch /data/app.txt
touch: /data/app.txt: Permission denied
```

Possible solutions:

* **During development**: Use your own UID and GID. The created files then
    belong to you:

    ```bash
    $ docker run --rm --user $(id -u):$(id -g) -v ./data:/data \
        alpine:3.25 touch /data/me.txt
    ```

* **In production**: Use a named volume. If a new volume is empty, Docker
    copies the content and the **ownership** of the directory from the image:

    ```bash
    $ docker run --rm -v demo-data:/data user-demo
    ```

* Change the owner of the host directory to the UID of the container:
    `sudo chown 10001:10001 data`

Don't use `chmod 777` to solve the problem. It gives every user on the host
write access to the directory.


## Step 5: Use User Namespaces

Some applications must run as root inside the container. With a **user
namespace**, the kernel translates the UIDs: root in the container becomes an
unprivileged user on the host.

| UID in the container | UID on the host                |
|----------------------|--------------------------------|
| 0 (root)             | 165536                         |
| 1                    | 165537                         |
| 10001                | 175537                         |
| 65535                | 231071                         |

The range of host UIDs is defined in `/etc/subuid`, and the range of GIDs in
`/etc/subgid`. In this example, 65536 ids starting from 165536 are used:

```
dockremap:165536:65536
```

### Enable User Namespaces

**Attention**: This changes the configuration of the Docker daemon for **all
containers** of the host. Use a virtual machine or a test system for this
step. Existing images, containers, and volumes are not deleted, but they are
not visible as long as the mapping is enabled.

1. Add the following entry to `/etc/docker/daemon.json`. With the value
    `default`, Docker creates the user `dockremap` and uses it for the
    mapping:

    ```json
    {
      "userns-remap": "default"
    }
    ```

2. Restart the daemon. Running containers are usually stopped:

    ```bash
    $ sudo systemctl restart docker
    ```

3. Check the configuration. The start value can be different on your system:

    ```bash
    $ grep dockremap /etc/subuid /etc/subgid
    /etc/subuid:dockremap:165536:65536
    /etc/subgid:dockremap:165536:65536

    $ docker info --format '{{.SecurityOptions}}'
    ```

    The list of security options must contain `name=userns`.

### Verify the Mapping

We repeat the experiments from step 1 and step 2:

```bash
$ docker run -d --name demo alpine:3.25 sleep 600

$ docker exec demo id -u
0

$ docker exec demo cat /proc/self/uid_map
         0     165536      65536

$ ps -o user,uid,args -p $(docker inspect -f '{{.State.Pid}}' demo)
USER       UID COMMAND
165536   165536 sleep 600

$ docker rm -f demo
```

The process is root inside the container, but on the host it runs as the
unprivileged user 165536. Therefore, it can't read `/etc/shadow` anymore:

```bash
$ docker run --rm -v /etc/shadow:/shadow:ro alpine:3.25 wc -l /shadow
wc: /shadow: Permission denied
```

### Limitations

* Host directories used as bind mounts must be accessible for the mapped UID,
    for example: `sudo chown 165536:165536 data`
* The options `--privileged`, `--network=host`, and `--pid=host` don't work
    together with user namespaces.
* The mapping can be disabled for a single container with `--userns=host`.
    This container then runs without the additional protection.
* All containers use the **same mapping**. User namespaces protect the host
    from the containers, but not the containers from each other.
* Members of the `docker` group can use `--userns=host` too. The group is
    still equivalent to root access.

To disable user namespaces, remove the entry from `daemon.json` and restart
the daemon.


## Step 6: Rootless Mode

With user namespaces, the containers are unprivileged, but the Docker daemon
itself still runs as root. In **rootless mode**, the daemon and the containers
run as a normal user. Even a vulnerability in the daemon doesn't lead directly
to root access.

Rootless mode requires the package `uidmap` and ranges for the user in
`/etc/subuid` and `/etc/subgid`. It is installed **without** `sudo`:

```bash
$ dockerd-rootless-setuptool.sh install

$ docker context use rootless
```

Some features are limited, see
[Docker Rootless Mode](https://docs.docker.com/engine/security/rootless/).


## Comparison

| Measure         | Container process | User on the host  | Docker daemon |
|-----------------|-------------------|-------------------|---------------|
| Default         | root              | root              | root          |
| Non-root user   | unprivileged      | same UID          | root          |
| User namespaces | root possible     | unprivileged      | root          |
| Rootless mode   | root possible     | unprivileged      | unprivileged  |

Recommendation:
* **Always** run applications as a non-root user.
* Use user namespaces or rootless mode as an additional layer, in particular
    if containers must run as root.
* Never use `--privileged`. In combination with root, it removes almost the
    complete isolation between the container and the host.


## Check Running Containers

```bash
# Show the configured user of all running containers
# (no user means root, unless the entrypoint changes the user)
$ docker ps -q | xargs -r docker inspect \
    --format '{{.Name}}: user={{.Config.User}}'

# Show the processes of a container with the UIDs of the host
$ docker top <container> -o uid,pid,cmd

# Find a missing USER instruction (DS-0002)
$ trivy config Dockerfile
```


## Clean Up

```bash
$ docker run --rm -v ./data:/data alpine:3.25 rm -f /data/root.txt

$ rm -r data

$ docker volume rm demo-data

$ docker image rm user-demo
```


## References

* [OWASP Docker Security: D01 - Secure User Mapping](https://github.com/OWASP/Docker-Security/blob/main/D01%20-%20Secure%20User%20Mapping.md)
* [Docker: Isolate Containers with a User Namespace](https://docs.docker.com/engine/security/userns-remap/)
* [Docker: Rootless Mode](https://docs.docker.com/engine/security/rootless/)
* [Dockerfile Reference: USER](https://docs.docker.com/reference/dockerfile/#user)
* [Linux Manual: user_namespaces(7)](https://man7.org/linux/man-pages/man7/user_namespaces.7.html)

_Egon Teiniker, 2025-2026, GPL v3.0_
