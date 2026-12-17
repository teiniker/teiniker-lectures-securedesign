# Docker Security Aspects

## Introduction

Docker containers provide additional protection over a native runtime by
**isolating applications** and by **reducing the attack surface** of the
application.
The complete runtime environment (code and configuration) can be inspected,
copied and deployed.
We know exactly what is running and can set it up again as needed for testing.

Docker also makes it easier and faster to push out **patches**.

Docker also increases **consistency in configuration**, which makes
hardening, auditing, and testing easier.

Docker allows us to build **lean images** that only contain what we put into
it. However, many containers are built on base OS images which are quite
large.
We have to work from **thin base images**.


## Container Security Issues

There are a number of **security issues with Docker containers** that we need
to manage:

* **Docker Daemon Attack Surface**:

    While using containers properly can reduce the system's attack surface,
    the Docker daemon itself exposes its own attack surface.
    Anyone with access to the Docker daemon control socket or API effectively
    has **root access to the host**.
    Therefore:
    * Only trusted users should be allowed to control a Docker daemon.
    * Use traditional UNIX permission checks to limit access to the control
        socket. Note that membership in the `docker` group is **equivalent
        to root access** on the host.
    * Do not mount the control socket (`/var/run/docker.sock`) into
        containers. A container with access to it can control the host.
    * Do not expose the Docker API over unprotected TCP. If remote access is
        needed, use SSH or TLS with client certificates.
    * If you run Docker on a server, it is recommended to run exclusively
        Docker on that server and to move all other services into containers
        controlled by Docker.

* **Lightweight Isolation**:

    It is important to understand that container isolation is **not as strong
    as VM isolation**. We should assume that it is possible to break out of a
    container, therefore:
    * **Make sure that you don't mix tiers on the same Docker host**: Public
        network-facing applications should run on a different VM or physical
        host than business logic services and database services.
    * **Consider running only one container per VM**: Some firms choose this
        approach to provide two layers of containment and isolation. This
        improves security at the cost of additional resources.


* **Limit Size of Images**:

    Many standard **images are fat** by default (in particular base OS
    images). They contain packages that we don't need and won't use. Cutting
    these packages out will:
    * Reduce the disk and memory footprint of the container.
    * Shorten container load time.
    * Reduce the attack surface of the runtime container.

    We can reduce this problem by:
    * **Using Minimal Base Images**:
        [Alpine](https://hub.docker.com/_/alpine),
        [Distroless](https://github.com/GoogleContainerTools/distroless).
    
    * **Building Images from Scratch**: Docker provides an **empty default
        image** called [scratch](https://hub.docker.com/_/scratch) which can
        be used to build up base images or other minimalist images.
    
    * **Using Tools to Strip Down Standard Images**: There are free tools
        available which can be used to strip down standard images, for example
        [Slim (formerly docker-slim)](https://github.com/slimtoolkit/slim).


* **Image Poisoning**:
    
    Docker makes it easy for developers to **download and work with pre-built
    images**. This makes it easy for them to introduce vulnerabilities by
    accident. The risks of using pre-built Docker images are similar to the
    risk of developers using open source software libraries and other
    components.

    While Docker is taking active steps to improve the security of images
    hosted in **Docker Hub**, we need to understand and manage the risk of
    building on public images.
    We need to check images downloaded from repositories:
    * Verify the **provenance of images**.

    * Ensure that the image has been **scanned or reviewed for
        vulnerabilities**.

    * **Test and review images before allowing them to be checked into our
        own registry** - this is a natural gate point for adding security
        checks.

    * Use [Official Images on Docker Hub](https://docs.docker.com/docker-hub/image-library/trusted-content/#docker-official-images)
        whenever possible.

    * Use **automated tools** to check images for known vulnerabilities:
        [Trivy](https://github.com/aquasecurity/trivy)
        (see our [Trivy examples](../image-analysis/trivy/README.md)),
        [Grype](https://github.com/anchore/grype),
        [Clair](https://github.com/quay/clair),
        [Docker Scout](https://docs.docker.com/scout/).


* **Managing Secrets**:

    Docker did not originally include any support for managing secrets.
    As a result, people hacked their own solutions:
    * **Passing secrets in environment variables**: Environment variables are
        discouraged because they are inherited by child processes, often end
        up in logs, and are visible in the output of `docker inspect`.

    * **Build-time variables**: Docker build args were not designed to handle
        secrets. Their values can remain in the image metadata, where anyone
        with access to the image can read them using `docker history`.

    Docker now provides native support that should be preferred:
    * **BuildKit build secrets** ([docker build --secret](https://docs.docker.com/build/building/secrets/))
        keep secrets out of the image and its layers at build time.

    * **Swarm secrets** ([docker secret](https://docs.docker.com/engine/swarm/secrets/))
        mount secrets into containers at runtime. They are only available to
        Swarm services, not to containers started with `docker run`.

    * **Compose secrets** ([secrets in Compose](https://docs.docker.com/compose/how-tos/use-secrets/))
        mount secrets as files under `/run/secrets` without using Swarm. The
        source file on the host is not encrypted and must be protected.

    For a general-purpose secret keeper, a tool such as
    [HashiCorp Vault](https://developer.hashicorp.com/vault) can be used.



* **User Namespace**:

    Docker uses several Linux namespaces, including: PID (processes), NET
    (network interfaces), MNT (filesystem mount points), UTS (hostname and
    NIS domain name), IPC (interprocess communication), and USER (user and
    group ids). The **kernel itself is shared** by all containers and the
    host.
    Other important resources are outside of the container, including all
    devices and filesystems under /sys.
    By default, **users are not namespaced in Docker**. The root user within
    the container has the same user id (0) as the root user on the host.
    Docker still restricts this user with a reduced set of capabilities and,
    where supported, seccomp and AppArmor profiles. However, a kernel or
    container runtime vulnerability, or a misconfiguration such as
    `--privileged`, could allow an attacker to compromise the host as root.

    It is possible to remap user ids inside the container to different,
    unprivileged user ids outside of the container. This is a setting of the
    **Docker daemon** (`userns-remap` in `/etc/docker/daemon.json`), not an
    option of a single container. When it is enabled, individual containers
    can only opt out of it by using `--userns=host`:
    [Isolate containers with a user namespace](https://docs.docker.com/engine/security/userns-remap/).


## Runtime Hardening

Even a carefully built image should be started with as **few privileges as
possible**. This limits what an attacker can do after compromising the
application inside the container.

* **Run as a non-root user**:
    By default, processes in a container run as root. Set a different user
    in the `Dockerfile`:

    ```Dockerfile
    FROM alpine:3.22
    RUN adduser -D -u 10001 app
    USER app
    ```
    The user can also be set at startup: `--user 10001:10001`.

* **Drop capabilities**:
    Linux capabilities split the power of root into smaller units. Remove all
    of them with `--cap-drop=ALL` and add back only those that are really
    needed, for example `--cap-add=NET_BIND_SERVICE`.

* **Prevent privilege escalation**:
    The option `--security-opt=no-new-privileges` prevents processes from
    gaining additional privileges, for example through setuid binaries.

* **Use a read-only root filesystem**:
    With `--read-only`, an attacker can't modify the application or install
    tools in the root filesystem. Use `--tmpfs /tmp` or volumes for
    directories that must be writable.

* **Limit resources**:
    By default, a container can use all CPU and memory resources of the host.
    Limits such as `--memory=256m`, `--cpus=1` and `--pids-limit=100` reduce
    the impact of denial-of-service attacks and fork bombs.

* **Avoid privileged containers**:
    The option `--privileged` gives a container all capabilities and access
    to all host devices, and it disables the seccomp and AppArmor profiles.
    In embedded projects, it is often used just to access hardware. Pass only
    the required device instead, for example `--device=/dev/ttyUSB0`.

_Example_: Start a hardened container

```bash
$ docker run --rm -it \
    --user 10001:10001 \
    --cap-drop=ALL \
    --security-opt=no-new-privileges \
    --read-only \
    --tmpfs /tmp \
    --memory=256m \
    --cpus=1 \
    --pids-limit=100 \
    alpine:3.22 sh
```

We can verify the restrictions inside the container:

```bash
$ id
uid=10001 gid=10001 groups=10001

$ touch /test
touch: /test: Read-only file system

$ grep -E 'CapEff|NoNewPrivs' /proc/self/status
CapEff:	0000000000000000
NoNewPrivs:	1
```

See also:
[docker container run](https://docs.docker.com/reference/cli/docker/container/run/),
[Resource constraints](https://docs.docker.com/engine/containers/resource_constraints/).

## References
* [Docker Homepage](https://www.docker.com/)

* [Docker Engine Security](https://docs.docker.com/engine/security/)

* **YouTube: Docker Security Essentials**:
    * [How To Secure Docker Containers](https://youtu.be/KINjI1tlo2w)
    * [Auditing Docker Security](https://youtu.be/mQkVB6KMHCg)
    * [Securing The Docker Host](https://youtu.be/egqSNqNISz0)
    * [Securing The Docker Daemon](https://youtu.be/70QOBVwLyC0)
    * [How To Secure & Harden Docker Containers](https://youtu.be/CQLtT_qeB40)

*Egon Teiniker, 2025-2026, GPL v3.0*
