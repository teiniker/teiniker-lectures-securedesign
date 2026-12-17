# Trivy 

The open-soucre vulnerability scanner trivy is for vulnerabilities (CVE) & 
misconfigurations across code repositories, binary artifacts, container images, and Kubernetes clusters.

## Installation

Debian/Ubuntu (Official):

```
URL: https://github.com/aquasecurity/trivy/releases
Download: trivy_0.76.2_Linux-64bit.deb
$ sudo dpkg -i trivy_0.76.2_Linux-64bit.deb
```

Verify: 

```
$ trivy --version
```
Version: 0.76.2


## Basic Docker Image Scan

Scann a Docker Image from alpine:

```
$ docker pull alpine

$ trivy image alpine:latest
```

During the scan trivy will:
* Download or update the vulnerability database
* Detect the operating system and installed packages
* Analyze OS and application dependencies
* Scan for known vulnerabilities and secrets
* Print a summarized vulnerability report

## Severity Filtering

For filtering we use an older image (f.e `docker pull alpine:3.1`)

Scan only **high** and **critical** vulnerabilities:

```
$ trivy image --severity HIGH,CRITICAL alpine:3.1
```

## Output Formats

JSON Output

```
$ trivy image --format json --output trivy-report.json alpine:latest
```

## Scan Dockerfiles 

Trivy can scan Dockerfiles for best-practice violations and misconfigurations.

```
$ trivy config Dockerfile
```

## References 

* [Trivy](https://trivy.dev/docs/latest/getting-started/)
* [DockerHub: alpine](https://hub.docker.com/_/alpine)
* [YouTube: Docker vulnerability scanning tool Trivy](https://www.youtube.com/watch?v=pZumqxTwLNw)


_Nicoletta Kähling and Egon Teiniker, 2025-2026, GPL v3.0_  

