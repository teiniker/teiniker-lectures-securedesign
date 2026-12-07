# NIST Password Policy Recommendations

The **National Institute of Standards and Technology (NIST)** publishes the
**Digital Identity Guidelines**. Requirements for passwords are part of
**NIST Special Publication (SP) 800-63B-4**, Authentication and Authenticator
Management, published in July 2025. It supersedes SP 800-63B (revision 3),
which was withdrawn on August 1, 2025.

The guidelines take the human element into account: instead of complex
composition rules and periodic changes, which lead to predictable passwords,
they focus on **length**, **blocklists**, and **password managers**.

Passwords are not phishing-resistant. A password (something you know) can be
stolen, so it should be combined with a second factor, such as a hardware
token or an authenticator app (something you have). This is called
**Multi-Factor Authentication (MFA)**.

## Requirements for Passwords

* **Minimum Password Length** depends on how the password is used:
    * Used as a **single-factor** authentication: at least **15 characters**
    * Used only as part of **multi-factor** authentication: at least
        **8 characters**

* **Maximum Password Length** should be **at least 64 characters**.

* **All printing ASCII characters**, the space character, and **Unicode
    characters** should be accepted. Each Unicode code point counts as a
    single character when evaluating the password length.

* **No composition rules**: verifiers shall not require mixtures of
    different character types (e.g. uppercase letters, digits, special
    characters).

* **Blocklist**: compare the prospective password against a list of values
    known to be **commonly-used, expected, or compromised**. The entire
    password is compared, not substrings or words contained in it.
    For example, the list may include:
    * Passwords obtained from previous breach corpuses
    * Dictionary words
    * Context-specific words, such as the name of the service, the username,
        and derivatives thereof

    If a password is rejected, the user must choose a different one and
    gets the **reason for the rejection**.

* **No password hints** accessible to an unauthenticated user, and **no
    knowledge-based authentication** (e.g. "What is your mother's maiden
    name?").

* **No periodic password changes**. A change is forced only if there is
    **evidence of compromise** of the password.

* **No truncation**: the password is requested and verified in full.

* **Support Password Managers**: the use of password managers and autofill
    shall be allowed, and the **paste** function should be permitted.

* **Show password option**: users should be able to display the password
    while typing it, instead of a series of dots or asterisks.

* **Guidance**: users get guidance on how to choose a strong password.


## Requirements for Verifiers

* Use **approved encryption and an authenticated protected channel** when
    requesting passwords.

* **Limit the number of failed login attempts** (rate limiting).

* **Store passwords** in a form that is resistant to offline attacks:
    * Passwords are **salted and hashed** using a suitable password hashing
        scheme (e.g. a key derivation function with a high cost factor).
    * The salt is at least **32 bits** long and is stored together with the
        resulting hash.
    * An additional keyed hashing or encryption step with a **secret key**
        should be performed. This key is stored separately from the hashed
        passwords.

## References

* [NIST SP 800-63B-4: Passwords](https://pages.nist.gov/800-63-4/sp800-63b.html#password)

* [NIST SP 800-63B-4 (CSRC)](https://csrc.nist.gov/pubs/sp/800/63/b/4/final)

* [Common-Credentials](https://github.com/danielmiessler/SecLists/tree/master/Passwords/Common-Credentials)


*Egon Teiniker, 2025-2026, GPL v3.0*
