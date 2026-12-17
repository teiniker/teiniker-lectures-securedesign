# ---------- Build Stage ----------

# Pin the base image to a version and a digest
FROM alpine:3.25@sha256:deacde40308b959536d03736c06b3d40e090189155a25fe244ec5c606cf9dc2e AS build

# Update the packages of the base image and install the build tools
RUN apk upgrade --no-cache && apk add --no-cache g++ make cmake

WORKDIR /app

# Copy only the files needed for the build
COPY CMakeLists.txt hello.cpp ./

# Build an optimized executable without debug symbols
RUN cmake -S . -B build -DCMAKE_BUILD_TYPE=Release \
    && cmake --build build \
    && strip build/hello

# ---------- Runtime Stage ----------

# Start from an empty image: no shell, no packages, no build tools
FROM scratch

# The executable belongs to root and can't be modified by the user
COPY --from=build --chown=0:0 --chmod=0555 /app/build/hello /hello

# Run as a non-root user (numeric, because there is no /etc/passwd)
USER 10001:10001

# The program terminates immediately, a health check makes no sense
HEALTHCHECK NONE

ENTRYPOINT ["/hello"]
