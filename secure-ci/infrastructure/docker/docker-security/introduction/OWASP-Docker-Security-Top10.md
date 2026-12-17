# OWASP Docker Security - Top 10

The OWASP Docker Top 10 describes the ten most important points for building
a **secure container environment**. It can be used as a specification for new
systems or as a checklist to audit existing ones.

In contrast to the well-known OWASP Top 10, this list does not rank risks
based on collected data. Its ten points are **proactive controls**: they
describe what we should do, not what can go wrong.

Most of the points also apply to other container technologies.


## Threats

The controls are derived from the following threats. In many of them, the
attacker has already exploited the application and has **shell access inside a
container**:

* **Container escape**: The attacker breaks out of the container, for example
    by using a kernel exploit, and gains access to the host.

* **Attacks via the network**: From inside the container, the attacker
    targets other containers, the orchestration tool, the host, or other
    resources in the network such as file shares or CI/CD servers.

* **Resource starvation**: A container consumes so much CPU, memory, network,
    or disk capacity that other containers and the host are affected.

* **Host compromise**: The attacker controls the host and therefore all
    containers running on it.

* **Manipulated images**: The attacker modifies an image on its way through
    the CI/CD pipeline, and the malicious image is deployed.


## Top 10 Controls

* **D01 - Secure User Mapping**\
    Applications in containers often run as `root`. This violates the
    principle of least privilege and helps attackers who manage to break out
    of the application into the container.
    * Create a user in the `Dockerfile` and activate it with `USER`.
    * Use user namespaces to map `root` in the container to an unprivileged
        user on the host.
    * Never use the `--privileged` option.

* **D02 - Patch Management Strategy**\
    The host, the container software, the orchestration tool, and the images
    will all have security bugs. Known bugs must be fixed in time. This is
    primarily a management process, not a technical task.
    * Define when regular and emergency patches are applied.
    * Rebuild and redeploy images frequently, and automate this process.
    * Scan images to verify that patching works.
    * Replace components before they reach their end of life.

* **D03 - Network Segmentation and Firewalling**\
    In a flat network, every container can talk to all other containers and
    possibly to management interfaces. The network must be designed upfront,
    so that a service can be reached only by its legitimate consumers.
    * Use separate networks, for example for frontend and backend services.
    * Publish only the ports that are really needed.
    * Never expose management interfaces to the internet.
    * Restrict outgoing connections as well.

* **D04 - Secure Defaults and Hardening**\
    Every unneeded component increases the attack surface. Components that
    are needed must be configured properly and locked down.
    * Use a minimal operating system for the host.
    * Use minimal images without unnecessary packages.
    * Drop capabilities and set `no-new-privileges`.
    * Don't disable the default seccomp, AppArmor, or SELinux protection.

* **D05 - Maintain Security Contexts**\
    Containers with different protection needs should not share a host. A
    vulnerable test container could otherwise open a backdoor to the
    production system.
    * Separate production from development and test environments.
    * Separate frontend services from backend services and databases.
    * Use at least separate virtual machines if physical hosts are limited.

* **D06 - Protect Secrets**\
    Services need passwords, tokens, private keys, or certificates to
    authenticate themselves. With these secrets, an attacker can access
    further data and services.
    * Never store secrets in images, Dockerfiles, or source code.
    * Use build secrets during the build and mounted secrets at runtime.
    * Replace secrets regularly, and immediately after a leak.

* **D07 - Resource Protection**\
    All containers on a host share its CPU, memory, disks, and network. A
    single container that gets out of control, deliberately or not, must not
    affect the others.
    * Limit memory and CPU with `--memory` and `--cpus`.
    * Limit the number of processes with `--pids-limit`.
    * Monitor the resource usage of running containers.

* **D08 - Container Image Integrity and Origin**\
    An image contains the operating system environment in which our code
    runs. It must be trustworthy from its origin to its deployment, and it
    must not be modified in transit or in the registry.
    * Use only images from trusted sources.
    * Pin base images to a digest (`image@sha256:...`), because tags can be
        moved to a different image.
    * Sign images and verify the signatures before deployment.

* **D09 - Follow Immutable Paradigm**\
    Many containers don't need to write to their filesystem once they are
    deployed. Starting them in read-only mode makes it harder for an attacker
    to modify the application or to install tools.
    * Start containers with `--read-only`.
    * Use `--tmpfs` or volumes only for directories that must be writable.
    * Mount volumes read-only (`:ro`) whenever possible.
    * Don't change running containers. Build and deploy a new image instead.

* **D10 - Logging**\
    Security-relevant events of containers, the orchestration tool, and the
    host must be logged. Otherwise, attacks are not detected and can't be
    analyzed.
    * Send logs to a remote system, since local logs can be lost or modified.
    * Use synchronized clocks, so that events can be correlated.
    * Protect logs against manipulation.
    * Don't write secrets to the logs.

Many of these controls are explained in more detail in
[Docker Security Aspects](README.md).


## Quick Checks

Some of the controls can be checked for a running container:

```bash
# D01: User of the container (empty output means root, unless the
#      entrypoint switches to a different user)
$ docker inspect --format '{{.Config.User}}' <container>

# D01: Is the container privileged?
$ docker inspect --format '{{.HostConfig.Privileged}}' <container>

# D03: Published ports
$ docker port <container>

# D04: Dropped capabilities and security options
$ docker inspect --format \
    '{{.HostConfig.CapDrop}} {{.HostConfig.SecurityOpt}}' <container>

# D07: Memory limit in bytes (0 means unlimited) and current usage
$ docker inspect --format '{{.HostConfig.Memory}}' <container>
$ docker stats --no-stream <container>

# D09: Is the root filesystem read-only?
$ docker inspect --format '{{.HostConfig.ReadonlyRootfs}}' <container>
```


## Project Status

The OWASP project describes itself as **work in progress**. The chapters D06,
D08, D09, and D10 contain only headings so far. For these points, the
descriptions above are based on the OWASP overview, and the measures were
added from general best practices.

The Docker Security Cheat Sheet is a good source for further measures.


## References

* [OWASP Docker Top 10 (Project Page)](https://owasp.org/www-project-docker-top-10/)
* [OWASP Docker Security (GitHub)](https://github.com/OWASP/Docker-Security),
    licensed under
    [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/)
* [Docker Security Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Docker_Security_Cheat_Sheet.html)

_Egon Teiniker, 2025-2026, GPL v3.0_
