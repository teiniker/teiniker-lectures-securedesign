# Docker Image Analysis: docker-cxx

In this example, we build a Docker image for a small C++ program, analyze it
with Docker and [Trivy](../trivy/README.md), and then improve it step by step.

The exact sizes and numbers of vulnerabilities shown here are snapshots. They
change with new package versions and new entries in the vulnerability database.


## Build a Docker Image

We can build an image from the `Dockerfile` that can be run as a container
just like an image pulled from Docker Hub.

```bash
# Build the Docker image with the tag "hello-cmake"
$ docker build -t hello-cmake .

# List local images to confirm the image was created
$ docker image ls

# Show the layers and build steps of the hello-cmake image
$ docker image history hello-cmake
```

The history shows where the size of the image comes from (shortened output):

```
CREATED BY                                      SIZE
CMD ["./hello"]                                 0B
WORKDIR /app/build                              4.1kB
RUN /bin/sh -c mkdir -p build && cd build &&…   311kB
COPY . . # buildkit                             24.6kB
WORKDIR /app                                    8.19kB
RUN /bin/sh -c apk add --no-cache g++ make c…   351MB
CMD ["/bin/sh"]                                 0B
ADD alpine-minirootfs-3.24.4-x86_64.tar.gz /…   9.09MB
```

Almost the complete image consists of **build tools** that are not needed to
run the program.


## Inspect the Image

The configuration and the content of an image can be analyzed without any
additional tools:

```bash
# Show the configured user (empty output means root)
$ docker image inspect --format '{{.Config.User}}' hello-cmake

# Show the user at runtime
$ docker run --rm hello-cmake id -un
root

# List the files in the application directory
$ docker run --rm hello-cmake ls /app
CMakeLists.txt
Dockerfile
README.md
build
hello.cpp

# Search for tools which are useful for an attacker
$ docker run --rm hello-cmake which g++ wget nc
/usr/bin/g++
/usr/bin/wget
/usr/bin/nc
```

We can see the following problems:
* The program runs as **root**.
* The image contains the **source code** and other project files, because
    `COPY . .` copies the complete directory.
* The image contains a compiler and network tools. An attacker can use them
    after breaking into the container.


## Scan the Image for Vulnerabilities

```bash
$ trivy image hello-cmake:latest
```
```
┌────────────────────────────────────┬────────┬─────────────────┬─────────┐
│               Target               │  Type  │ Vulnerabilities │ Secrets │
├────────────────────────────────────┼────────┼─────────────────┼─────────┤
│ hello-cmake:latest (alpine 3.24.4) │ alpine │       37        │    -    │
└────────────────────────────────────┴────────┴─────────────────┴─────────┘
```

The detailed report starts with a summary by severity:

```
Total: 37 (UNKNOWN: 0, LOW: 10, MEDIUM: 17, HIGH: 10, CRITICAL: 0)
```

How to read the report:
* **Library** and **Installed Version** show the affected package.
* **Fixed Version** shows the version which contains the fix. If there is
    one, an update solves the problem.
* The same vulnerability is counted once **per package**. Here, the 37
    findings are caused by only 19 different CVEs.
* A finding doesn't mean that our program can be attacked. We have to check
    if the vulnerable function is used at all.

To find out where the vulnerabilities come from, we scan the base image:

```bash
$ trivy image alpine:latest
```

In this case, 34 of the 37 findings are already part of the **base image**.

Useful options:

```bash
# Show only severe vulnerabilities
$ trivy image --severity HIGH,CRITICAL hello-cmake:latest

# Show only vulnerabilities for which a fix is available
$ trivy image --ignore-unfixed hello-cmake:latest
```


## Scan the Dockerfile

Trivy can also find misconfigurations in the `Dockerfile`:

```bash
$ trivy config Dockerfile
```

| ID      | Severity | Finding                                          |
|---------|----------|--------------------------------------------------|
| DS-0001 | MEDIUM   | The base image uses the tag `latest`             |
| DS-0002 | HIGH     | There is no `USER` command with a non-root user  |
| DS-0013 | MEDIUM   | `RUN cd ...` is used instead of `WORKDIR`        |
| DS-0026 | LOW      | There is no `HEALTHCHECK` instruction            |

Not every finding is relevant. A `HEALTHCHECK`, for example, makes sense for
a service, but not for a program that terminates immediately.


## Clean Up

```bash
$ docker image rm hello-cmake:latest hello-cmake:multi-stage hello-cmake:build
```


## References

* [Trivy Examples](../trivy/README.md)
* [Docker Security Aspects](../../introduction/README.md)
* [Docker: Multi-Stage Builds](https://docs.docker.com/build/building/multi-stage/)
* [Docker: Building Best Practices](https://docs.docker.com/build/building/best-practices/)
* [Trivy Documentation](https://trivy.dev/docs/latest/)

*Egon Teiniker, 2025-2026, GPL v3.0*
