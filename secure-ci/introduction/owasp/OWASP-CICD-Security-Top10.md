# OWASP CI/CD Security Risks Top 10

The [OWASP Top 10 CI/CD Security Risks](
https://owasp.org/www-project-top-10-ci-cd-security-risks/) is an awareness
document for the security of **CI/CD (Continuous Integration / Continuous
Delivery) systems**, such as source code management (SCM) systems, build
servers, and artifact repositories. It was published in 2022 (version 1.0).

CI/CD systems have access to the source code, to secrets, and to the
production environment. Therefore, they have become a popular target for
attackers: a compromised pipeline can ship malicious code to all users of
an application (**software supply chain attack**).

* **CICD-SEC-1: Insufficient Flow Control Mechanisms**\
    An attacker who has obtained permissions to a system (e.g. SCM, CI, or
    artifact repository) can push malicious code or artifacts down the
    pipeline on their own, because there are no mechanisms which enforce
    additional approval or review.

* **CICD-SEC-2: Inadequate Identity and Access Management**\
    It is difficult to manage the vast amount of identities across all
    CI/CD systems, both human and programmatic accounts. Poorly managed
    identities (e.g. overly permissive, stale, local, or shared accounts)
    increase the likelihood and the damage of their compromise.

* **CICD-SEC-3: Dependency Chain Abuse**\
    An attacker abuses flaws in how engineering workstations and build
    environments fetch code dependencies, so that a malicious package is
    fetched and executed when it is pulled, e.g. through dependency
    confusion, typosquatting, or a hijacked package.

* **CICD-SEC-4: Poisoned Pipeline Execution (PPE)**\
    An attacker with access to the source control system, but without
    access to the build environment, manipulates the pipeline
    configuration or files referenced by it (e.g. build scripts), so that
    malicious commands are executed in the build process.

* **CICD-SEC-5: Insufficient PBAC (Pipeline-Based Access Controls)**\
    Pipeline execution nodes have access to many resources and systems
    within and outside the execution environment. Malicious code running
    in a pipeline can abuse the permissions granted to the pipeline to
    move laterally to other systems.

* **CICD-SEC-6: Insufficient Credential Hygiene**\
    An attacker can obtain and use secrets and tokens spread throughout
    the pipeline, due to flawed access controls, insecure secret
    management (e.g. secrets in code, build logs, or container image
    layers), and overly permissive credentials.

* **CICD-SEC-7: Insecure System Configuration**\
    Flaws in the security settings, configuration, and hardening of the
    CI/CD systems (SCM, CI, artifact repositories), e.g. outdated versions,
    overly permissive network access, or insecure default settings, are
    often easy targets for attackers.

* **CICD-SEC-8: Ungoverned Usage of 3rd Party Services**\
    Third-party services (e.g. apps, plugins, or integrations) are easy to
    connect to the SCM or CI systems and are often granted too many
    permissions. Without governance, they widen the attack surface of the
    organization.

* **CICD-SEC-9: Improper Artifact Integrity Validation**\
    An attacker with access to one of the systems in the pipeline can push
    a malicious but benign-looking artifact (code or binary) through the
    pipeline, because there is no mechanism which validates the integrity
    of code and artifacts.

* **CICD-SEC-10: Insufficient Logging and Visibility**\
    An attacker can carry out malicious activities within the CI/CD
    environment without being detected, and it is hard to investigate the
    attack afterwards, because logging, monitoring, and alerting are
    missing.


## Countermeasures

The OWASP project recommends countermeasures for each risk. The most
important ones are:

| Risk        | Countermeasures                                             |
|-------------|-------------------------------------------------------------|
| CICD-SEC-1  | Branch protection, mandatory reviews, no unreviewed code    |
|             | in production deployments                                   |
| CICD-SEC-2  | Central identity provider, least privilege, remove stale    |
|             | accounts, no shared accounts                                |
| CICD-SEC-3  | Internal package proxy, pinned versions, checksum and       |
|             | signature verification                                      |
| CICD-SEC-4  | Run unreviewed code on isolated nodes without secrets,      |
|             | review CI configuration files, gate pipelines from forks    |
| CICD-SEC-5  | Separate nodes per sensitivity, clean nodes after each run, |
|             | restrict network access of execution nodes                  |
| CICD-SEC-6  | Short-lived credentials, secret scanning, secrets scoped    |
|             | per pipeline, no secrets in logs or images                  |
| CICD-SEC-7  | Inventory and patching, hardening, periodic configuration   |
|             | reviews                                                     |
| CICD-SEC-8  | Approve and review third parties, least privilege, remove   |
|             | unused integrations                                         |
| CICD-SEC-9  | Sign code and artifacts, verify signatures (e.g. Sigstore,  |
|             | in-toto, SLSA), signed commits                              |
| CICD-SEC-10 | Inventory of all systems, audit logs, central log storage   |
|             | (SIEM), alerting on anomalies                               |

Many of these countermeasures follow the same **secure design
principles** as in application security: **least privilege**,
**separation of duties** (e.g. reviews), **defense in depth**, and
**complete mediation** (validate every step of the pipeline).


## Relation to the OWASP Top 10

The OWASP Top 10:2025 for web applications contains the category
**A03:2025 - Software Supply Chain Failures**, which explicitly includes
insecure build servers and CI/CD pipelines. The CI/CD Security Risks Top
10 describes this part of the supply chain in more detail.

Also, **A08:2025 - Software or Data Integrity Failures** is closely
related to CICD-SEC-9 (Improper Artifact Integrity Validation), and
**A09:2025 - Security Logging and Alerting Failures** to CICD-SEC-10
(Insufficient Logging and Visibility).


## References

* [OWASP Top 10 CI/CD Security Risks](
    https://owasp.org/www-project-top-10-ci-cd-security-risks/)

* [GitHub: Top 10 CI/CD Security Risks](
    https://github.com/cider-security-research/top-10-cicd-security-risks)


*Egon Teiniker, 2017-2026, GPL v3.0*
