# Docker Image Security: docker-cxx-secure

This example is the improved version of [docker-cxx](../docker-cxx/README.md).
The program is the same, but the problems found during the image analysis have
been fixed.

The sizes and numbers of vulnerabilities shown here are snapshots. They change
with new package versions and new entries in the vulnerability database.


## Fixes 

### Pinned Base Image

```Dockerfile
FROM alpine:3.25@sha256:... AS build
```

A tag can be moved to a different image at any time. A **digest** identifies
exactly one image, so every build starts from the same base image.

The disadvantage is that a pinned image doesn't receive updates. The digest
must be updated regularly, either by a tool such as Renovate or Dependabot, or
manually:

```bash
$ docker buildx imagetools inspect alpine:3.25
```

### Updated Packages

```Dockerfile
RUN apk upgrade --no-cache && apk add --no-cache g++ make cmake
```

Even the current base image contained three known vulnerabilities, for which
updates were already available. `apk upgrade` installs these updates.

This is a trade-off: The package versions now depend on the time of the build,
thus the build is not fully reproducible. Also note that Docker caches this
step. Use `--no-cache` to get the latest updates.

### Multi-Stage Build with an Empty Runtime Image

```Dockerfile
FROM scratch
COPY --from=build --chown=0:0 --chmod=0555 /app/build/hello /hello
```

The final image contains a single file. There is no shell, no package manager,
and no compiler that an attacker could use. The executable belongs to root and
is not writable, so the program can't modify itself.

The image `scratch` contains no shared libraries. Therefore, the executable is
statically linked.

### Minimal Build Context

The file `.dockerignore` excludes everything except the files needed for the
build:

```
*
!CMakeLists.txt
!hello.cpp
```

This prevents files such as `.git` or `.env` from being copied into an image
by accident. In addition, the `Dockerfile` copies the files by name instead of
using `COPY . .`. New source files must be added in both places.

### Non-Root User

```Dockerfile
USER 10001:10001
```

We use numeric ids because `scratch` contains no `/etc/passwd` file.

### Health Check

The program terminates immediately, so a health check makes no sense. With
`HEALTHCHECK NONE` we document this decision. A service should have a real
health check instead.

### Compiler and Linker Hardening

The flags in `CMakeLists.txt` make it harder to exploit memory errors:

| Flag                       | Effect                                     |
|----------------------------|--------------------------------------------|
| `-Wall -Wextra -Wpedantic` | Report suspicious code                     |
| `-fstack-protector-strong` | Detect stack buffer overflows              |
| `-D_FORTIFY_SOURCE=2`      | Add checks to unsafe library functions (*) |
| `-fPIE`, `-static-pie`     | Allow random load addresses (ASLR)         |
| `-z relro`, `-z now`       | Make relocation data read-only             |
| `-z noexecstack`           | Don't execute code on the stack            |

(*) The checks must be supported by the C library.

Our small program has no buffers, thus it doesn't benefit from all of these
flags. They become important as soon as a program processes external input.

`CMakeLists.txt` also uses the correct project name now, and the program
includes the C++ header `<cstdio>` instead of `<stdio.h>`.


## Build and Run

```bash
$ docker build --pull --no-cache -t hello-cmake-secure .

$ docker run --rm hello-cmake-secure
```

A secure image should also be started with as few privileges as possible:

```bash
$ docker run --rm \
    --cap-drop=ALL \
    --security-opt=no-new-privileges \
    --read-only \
    --network=none \
    --memory=32m \
    --cpus=0.5 \
    --pids-limit=10 \
    hello-cmake-secure
```

## Verify the Fixes

```bash
# Scan the Dockerfile: 0 misconfigurations
$ trivy config Dockerfile

# Scan the final image
$ trivy image hello-cmake-secure

# Scan the build stage: 0 vulnerabilities
$ docker build --target build -t hello-cmake-secure:build .
$ trivy image hello-cmake-secure:build

# Show the user and the layers
$ docker image inspect --format '{{.Config.User}}' hello-cmake-secure
10001:10001
$ docker image history hello-cmake-secure

# There is no shell in the image, so this command must fail
$ docker run --rm --entrypoint sh hello-cmake-secure
```

**Important**: Trivy can't analyze the final image, because it contains no
package database. An empty report is therefore no proof of security. The
libraries linked into the executable come from the build stage, so we have to
**scan the build stage** as well.


## Results

| Property                   | docker-cxx     | docker-cxx-secure |
|----------------------------|----------------|-------------------|
| Disk usage                 | 488 MB         | 34 kB             |
| User                       | root           | 10001             |
| Dockerfile findings        | 4              | 0                 |
| Findings in the image      | 37 (3 updated) | none reported     |
| Build stage findings       | no build stage | 0                 |


## Remaining Risks

* New vulnerabilities are found every day. The image must be rebuilt and
    scanned regularly, for example in a scheduled CI job.
* The image is not signed. Before it is distributed using a registry, it
    should be signed, for example with
    [Cosign](https://github.com/sigstore/cosign).
* Errors in our own code are not detected by an image scan. Use static code
    analysis and tests to find them.
* All containers share the kernel of the host, which must be kept up to date.


## Clean Up

```bash
$ docker image rm hello-cmake-secure:latest hello-cmake-secure:build
```


## References

* [Docker Image Analysis - docker-cxx](../docker-cxx/README.md)
* [Docker: Building Best Practices](https://docs.docker.com/build/building/best-practices/)
* [Docker: Build Context and .dockerignore](https://docs.docker.com/build/concepts/context/)
* [OpenSSF: Compiler Options Hardening Guide for C and C++](https://best.openssf.org/Compiler-Hardening-Guides/Compiler-Options-Hardening-Guide-for-C-and-C++.html)

*Egon Teiniker, 2025-2026, GPL v3.0*
