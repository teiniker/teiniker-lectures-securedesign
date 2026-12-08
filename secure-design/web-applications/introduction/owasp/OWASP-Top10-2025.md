# OWASP Top 10 - 2025

The [OWASP Top 10](https://top10.owasp.org/2025/) is a standard awareness
document for developers and web application security. It represents a
broad consensus about the most critical security risks to web
applications.

* **A01:2025 - Broken Access Control**\
    Access control enforces policy such that users cannot act outside of
    their intended permissions. Failures typically lead to unauthorized
    information disclosure, modification, or destruction of data, or to
    performing a business function outside the user's limits.
    Server-Side Request Forgery (SSRF) is now part of this category.

* **A02:2025 - Security Misconfiguration**\
    A system, application, or cloud service is set up incorrectly from a
    security perspective, e.g. missing hardening, unnecessary features,
    default accounts, verbose error messages, or missing security
    headers.

* **A03:2025 - Software Supply Chain Failures**\
    Breakdowns or compromises in the process of building, distributing,
    or updating software. They are often caused by vulnerable or
    malicious third-party code, tools, or dependencies, but also by
    insecure build servers and CI/CD pipelines.

* **A04:2025 - Cryptographic Failures**\
    Data in transit should be encrypted at the transport layer, and
    sensitive data (e.g. passwords, credit card numbers, health records,
    personal information) needs extra protection at rest. Failures
    include missing or weak encryption, weak password hashing, and poor
    key management.

* **A05:2025 - Injection**\
    An application flaw that allows untrusted user input to be sent to
    an interpreter (e.g. SQL, NoSQL, OS command, LDAP) and causes it to
    execute parts of that input as commands. This category also
    includes Cross-Site Scripting (XSS).

* **A06:2025 - Insecure Design**\
    A broad category representing missing or ineffective control design.
    An insecure design cannot be fixed by a perfect implementation,
    because the necessary security controls were never created. Threat
    modeling and secure design patterns help to prevent it.

* **A07:2025 - Authentication Failures**\
    An attacker is able to trick a system into recognizing an invalid or
    incorrect user as legitimate, e.g. through credential stuffing, brute
    force, default or weak passwords, missing multi-factor
    authentication, or weak session management.

* **A08:2025 - Software or Data Integrity Failures**\
    Code and infrastructure that does not protect against invalid or
    untrusted code or data being treated as trusted, e.g. plugins from
    untrusted sources or CDNs, auto-updates without signature
    verification, or insecure deserialization.

* **A09:2025 - Security Logging and Alerting Failures**\
    Without logging and monitoring, attacks and breaches cannot be
    detected, and without alerting, it is very difficult to respond
    quickly. Security relevant events, such as logins, failed logins, and
    access control failures, must be logged and trigger alerts.

* **A10:2025 - Mishandling of Exceptional Conditions**\
    Programs fail to prevent, detect, and respond to unusual and
    unpredictable situations, which leads to crashes, unexpected
    behavior, and vulnerabilities, e.g. failing open, inconsistent state
    after a partial transaction, or sensitive information in error
    messages.


## Changes Compared to 2021

The 2025 list contains **two new categories** and **one
consolidation**:

| 2025 | Category                                | 2021           |
|------|-----------------------------------------|----------------|
| A01  | Broken Access Control                   | A01, A10       |
| A02  | Security Misconfiguration               | A05            |
| A03  | Software Supply Chain Failures          | A06 (extended) |
| A04  | Cryptographic Failures                  | A02            |
| A05  | Injection                               | A03            |
| A06  | Insecure Design                         | A04            |
| A07  | Authentication Failures                 | A07 (renamed)  |
| A08  | Software or Data Integrity Failures     | A08 (renamed)  |
| A09  | Security Logging and Alerting Failures  | A09 (renamed)  |
| A10  | Mishandling of Exceptional Conditions   | new            |

* **New**: A03 Software Supply Chain Failures extends the former
    "Vulnerable and Outdated Components" to the whole supply chain
    (dependencies, build systems, distribution). A10 Mishandling of
    Exceptional Conditions is a completely new category.

* **Consolidated**: SSRF (A10:2021) is now part of A01 Broken Access
    Control.

* **Moved**: Security Misconfiguration moved up from #5 to #2.
    Cryptographic Failures, Injection, and Insecure Design each moved
    down two positions.

* **Renamed**: A07 (formerly "Identification and Authentication
    Failures"), A08 (formerly "Software and Data Integrity Failures"),
    and A09 (formerly "Security Logging and Monitoring Failures").

![2021 vs. 2025](figures/OWASP-2021-2025.png)

Source: [OWASP Top 10:2025](https://top10.owasp.org/2025/0x00_2025-Introduction/)


## Methodology

The OWASP Top 10 is "data-informed, but not blindly data-driven":

* Contributors provided test data for over **2.8 million applications**.

* Eight categories are ranked based on the contributed data. Two
    categories are selected by a **community survey** of security
    practitioners, to cover risks which are not yet visible in testing
    data (e.g. Software Supply Chain Failures, Security Logging and
    Alerting Failures).

* Each category groups related weaknesses from the **Common Weakness
    Enumeration** (CWE). In total, 248 CWEs are mapped to the ten
    categories, with at most 40 CWEs per category.


## History

* [OWASP Top Ten 2021](OWASP-Top10-2021.md)
* [OWASP Top Ten 2017](https://owasp.org/www-project-top-ten/2017/)


## References

* [OWASP Top 10:2025](https://top10.owasp.org/2025/)
* [OWASP Top 10:2025 - Introduction](
    https://top10.owasp.org/2025/0x00_2025-Introduction/)
* [OWASP Top Ten Project](https://owasp.org/www-project-top-ten/)

The OWASP Top 10 is licensed under the
[Creative Commons Attribution 3.0 Unported License](
http://creativecommons.org/licenses/by/3.0/).

*Egon Teiniker, 2020-2026, GPL v3.0*
