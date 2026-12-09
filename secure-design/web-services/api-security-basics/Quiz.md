# Quiz: API Security Basics

The following questions refer to the examples in this directory.
Each question has four options, and **1 to 4 options are correct**.
Select **all** correct options.


## Questions

### Question 1: TLS and Basic Authentication

A client accesses `SpringBoot-ArticleService-BasicAuth` with:

```
$ curl -v -k -u homer:homer https://localhost:8443/articles

GET /articles HTTP/1.1
Host: localhost:8443
Authorization: Basic aG9tZXI6aG9tZXI=
```

Which statements are correct?

- [ ] A) The option `-k` disables the encryption of the connection, so
  the `Authorization` header is sent in plaintext.
- [ ] B) The option `-k` disables the verification of the server
  certificate, which makes a man-in-the-middle attack possible.
- [ ] C) Because the credentials are Base64 encoded, Basic
  Authentication can be used safely over plain HTTP.
- [ ] D) Everyone who can read the header can decode
  `aG9tZXI6aG9tZXI=` to `homer:homer`.


### Question 2: Keystore and Truststore

The Java clients in `api-clients` connect to a server that uses a
self-signed certificate stored in `server.jks`.

Which statements are correct?

- [ ] A) Copying `server.jks` to the client and using it as truststore
  is a bad idea, because it distributes the server's private key.
- [ ] B) The client's truststore must contain the server's private key
  to verify the server's certificate.
- [ ] C) Before answering `yes` to `Trust this certificate?`, the
  certificate fingerprint should be compared with a trusted source.
- [ ] D) The password of a truststore does not protect secret keys,
  but the integrity of the file.


### Question 3: Password Storage

In `SpringBoot-ArticleService-BasicAuth-DB`, the password of `burns`
is stored as:

```
$2a$10$VklAal7VhCAQckGzQbM0B.qtXg/JUfLDOahUbpiFeBfkXGnqAIcNK
```

Which statements are correct?

- [ ] A) `10` is the cost factor, i.e. BCrypt uses 2^10 iterations of
  its key setup.
- [ ] B) The salt is stored together with the hash in the same string.
- [ ] C) Two users with the same password get different BCrypt values.
- [ ] D) Compared to a raw SHA-256 hash, a password cracker like John
  the Ripper can test far fewer guesses per second.


### Question 4: Password Policy

A service uses passwords as the **only** authentication factor.
Which rules are compliant with NIST SP 800-63B-4?

- [ ] A) Passwords must have at least 15 characters.
- [ ] B) New passwords are compared against a blocklist of common and
  compromised passwords.
- [ ] C) Passwords must be changed every 90 days.
- [ ] D) Users may paste passwords from a password manager.


### Question 5: Function-Level Authorization

In `SpringBoot-ArticleService-Authorization-Method`, the
`SecurityFilterChain` contains:

```Java
.requestMatchers("/articles/**").permitAll()
```

The controller methods are annotated, e.g.:

```Java
@PreAuthorize("hasRole('ROLE_ADMIN')")
@GetMapping
ResponseEntity<?> findAll() { ... }

@PreAuthorize("hasRole('ROLE_USER')")
@GetMapping("/{id}")
ResponseEntity<Article> findById(@PathVariable Long id) { ... }
```

Users: `burns` (roles `ADMIN`, `USER`), `homer` (role `USER`).

Which statements are correct?

- [ ] A) `GET /articles` without credentials returns `200 OK`, because
  the filter chain uses `permitAll()`.
- [ ] B) `GET /articles` as `homer` returns `403 Forbidden`.
- [ ] C) `GET /articles/1` as `homer` returns `200 OK`.
- [ ] D) If the class `MethodSecurityConfig` is deleted, the
  `@PreAuthorize` annotations are ignored and anonymous clients can
  delete articles.


### Question 6: Object-Level Authorization

`SpringBoot-BookService-UUID` uses random UUIDs as book ids:

```
GET /books/da42b451-11e1-4ac9-be5e-dd3b767be1ba
```

Which statements are correct?

- [ ] A) UUIDs make the enumeration of object ids (`/books/1`,
  `/books/2`, ...) practically impossible.
- [ ] B) UUIDs implement object-level authorization, so no further
  access checks are needed.
- [ ] C) Sequential ids would be just as secure, as long as
  `GET /books` requires authentication.
- [ ] D) Correct object-level authorization checks for every access
  whether the authenticated user may access this specific object.


### Question 7: JSON Web Tokens

In `SpringBoot-Book-Authorization-jwt`, user `student` receives a
signed token (HS256) with the payload:

```json
{
  "iss": "https://localhost:8443",
  "sub": "student",
  "exp": 1796738563,
  "scope": "books:read"
}
```

Which statements are correct?

- [ ] A) The payload is encrypted with HS256, so it is safe to put
  secrets into it.
- [ ] B) If `student` changes the scope to `books:read books:write`,
  the token is rejected with `401 Unauthorized`, because the
  signature no longer matches.
- [ ] C) Everyone who has the token can read its claims without
  knowing the secret key.
- [ ] D) Because the server is stateless, it can revoke a stolen token
  immediately.


### Question 8: JWT Configuration

The `SecurityConfig` of the JWT example contains:

```Java
if(key.length < 32)
    throw new IllegalStateException("JWT secret must have at least 256 bits!");
...
NimbusJwtDecoder.withSecretKey(key)
        .macAlgorithm(MacAlgorithm.HS256)
        .build();
...
.requestMatchers(GET, "/books/**").hasAuthority("SCOPE_books:read")
.requestMatchers(DELETE, "/books/**").hasAuthority("SCOPE_books:write")
.anyRequest().denyAll()
```

Which statements are correct?

- [ ] A) The minimum key length makes an offline brute-force attack on
  the secret key using a captured token infeasible.
- [ ] B) Fixing the algorithm to `HS256` prevents algorithm confusion
  attacks, e.g. a token with `"alg": "none"`.
- [ ] C) `anyRequest().denyAll()` blocks all endpoints that are not
  explicitly listed, even for clients with a valid token.
- [ ] D) A valid token with scope `books:read` sent to
  `DELETE /books/{id}` results in `403 Forbidden`, while an expired
  token results in `401 Unauthorized`.


### Question 9: Input Validation

In `SpringBoot-BeanValidation-Book`, the ISBN is validated with:

```Java
@Pattern(regexp="^[0-9]{3}-[0-9]{10}$", message="Invalid ISBN format!")
private String isbn;
```

Which statements are correct?

- [ ] A) If the controller method parameter is not annotated with
  `@Valid`, Spring still evaluates the constraints automatically.
- [ ] B) An invalid ISBN is stored anyway, and a warning is written to
  the log file.
- [ ] C) The pattern describes what is allowed and rejects everything
  else (allowlist approach).
- [ ] D) Bean Validation replaces the need for parameterized SQL
  queries in the persistence layer.


### Question 10: API Monitoring

`SpringBoot-Actuator` is configured with:

```
management.endpoints.web.exposure.include=*
management.endpoint.env.show-values=ALWAYS
```

An attacker runs `gobuster` against the service and finds
`/actuator/env` and `/actuator/heapdump` with status `200`.

Which statements are correct?

- [ ] A) A heap dump only contains class names and statistics, so it
  does not reveal sensitive data.
- [ ] B) Only the required endpoints should be exposed (e.g.
  `include=health,info`), and management endpoints should require
  authentication and authorization.
- [ ] C) If `gobuster` reports `401` or `403` for a path, the endpoint
  does not exist.
- [ ] D) `/actuator/env` is harmless, because it only shows the names
  of environment variables, never their values.


## Answers

### Answer 1: B, D

* A) Wrong. `-k` (`--insecure`) does not disable encryption. The
    connection is encrypted, but the client does not check **with
    whom** it communicates.
* B) Correct. An attacker can present their own certificate and read
    or modify all traffic, including the credentials.
* C) Wrong. Base64 is an **encoding, not encryption**. Basic
    Authentication must always be combined with TLS.
* D) Correct. `echo 'aG9tZXI6aG9tZXI=' | base64 --decode` prints
    `homer:homer`. The credentials are sent with **every** request.


### Answer 2: A, C, D

* A) Correct. Only the certificate should be exported
    (`keytool -exportcert`) and imported into a new truststore.
    Whoever has the private key can impersonate the server.
* B) Wrong. A truststore contains **only certificates**
    (`trustedCertEntry`). The private key never leaves the server.
* C) Correct. This is the moment where trust is established. If an
    attacker's certificate is imported, the client trusts the attacker.
* D) Correct. Nobody should be able to add their own certificate
    unnoticed.


### Answer 3: A, B, C, D

* A) Correct. `$2a$` identifies the BCrypt version, `10` is the cost
    factor. It can be increased as hardware gets faster.
* B) Correct. The 22 characters after `$10$` are the salt, followed
    by the hash.
* C) Correct. Each password gets a random salt, so precomputed
    (rainbow) tables do not work, and every hash must be attacked
    individually.
* D) Correct. SHA-256 is designed to be fast, BCrypt is deliberately
    slow. This makes offline brute-force attacks much more expensive.


### Answer 4: A, B, D

* A) Correct. For single-factor authentication, NIST requires at
    least 15 characters (8 only if the password is part of MFA).
* B) Correct. Blocklists replace composition rules, which lead to
    predictable passwords like `Password1!`.
* C) Wrong. NIST recommends **no periodic changes**. A change is
    forced only on evidence of compromise.
* D) Correct. Password managers, autofill, and paste should be
    allowed.


### Answer 5: B, C, D

* A) Wrong. The filter chain lets the request pass, but `@PreAuthorize`
    denies access for the anonymous user. Spring Security asks for
    authentication and returns `401 Unauthorized`.
* B) Correct. `homer` is authenticated, but lacks `ROLE_ADMIN`.
* C) Correct. `homer` has `ROLE_USER`.
* D) Correct. `@EnableGlobalMethodSecurity(prePostEnabled = true)`
    activates `@PreAuthorize`. Without it, the annotations are silently
    ignored, and because of `permitAll()` the API is open to everyone.
    The application still starts without errors. Defense in depth:
    also restrict the URLs in the filter chain, and test the expected
    `401` and `403` responses.


### Answer 6: A, D

* A) Correct. A random UUID contains 122 random bits and cannot be
    guessed in practice.
* B) Wrong. UUIDs only make ids hard to guess (security through
    obscurity). In this example, `GET /books` even returns all ids,
    and every client can `PUT` or `DELETE` any book. This is Broken
    Object Level Authorization (OWASP API1:2023).
* C) Wrong. Authentication does not answer the question whether a
    user may access a **specific** object. Any authenticated user
    could still enumerate and access all books.
* D) Correct. E.g. store the owner with each book and compare it with
    the authenticated principal on every access.


### Answer 7: B, C

* A) Wrong. HS256 is a **signature** (HMAC), not encryption. Header
    and payload are only Base64URL encoded.
* B) Correct. The `JwtDecoder` recomputes the HMAC with the secret
    key. Without the key, `student` cannot create a valid signature.
    The signature guarantees **integrity and authenticity**.
* C) Correct. The claims can be decoded e.g. with jwt.io. Never put
    secrets or sensitive personal data into a JWT.
* D) Wrong. Because the server stores no tokens, it **cannot** revoke
    them. A stolen token is valid until it expires. The example
    limits the damage with a short lifetime (10 minutes) and scopes.


### Answer 8: A, B, C, D

* A) Correct. With HS256, all tokens depend on the secret key. A short
    key could be found by brute force on a captured token, after which
    an attacker can forge arbitrary tokens. RFC 7518 requires at least
    256 bits.
* B) Correct. The `alg` header is controlled by the client. The server
    must decide which algorithm is valid.
* C) Correct. This is **default deny**: a new endpoint (e.g.
    `POST /books`) added later is blocked until a rule is defined.
    With `anyRequest().authenticated()`, every valid token would get
    access, regardless of its scope.
* D) Correct. A valid token means successful authentication, but the
    missing scope `books:write` causes an authorization failure (`403`).
    An expired token fails authentication (`401`).


### Answer 9: C

* A) Wrong. Without `@Valid`, the constraints are **not evaluated**
    and every value is accepted.
* B) Wrong. Spring throws a `MethodArgumentNotValidException`, and the
    client gets `400 Bad Request`. The book is not stored.
* C) Correct. Defining what is allowed is more robust than trying to
    list all dangerous inputs (blocklist).
* D) Wrong. Input validation is an additional layer (defense in
    depth). It does not replace output encoding or parameterized
    queries, because not every field can be restricted that strictly.


### Answer 10: B

* A) Wrong. A heap dump contains the **memory content** of the JVM,
    including credentials, tokens, session data, and keys.
* B) Correct. In addition: disable sensitive endpoints, never show
    values, use TLS, and run the management endpoints on a separate
    port that is not reachable from the internet.
* C) Wrong. `401` and `403` mean that the endpoint **exists** but is
    protected. Only `404` means that it does not exist.
* D) Wrong. With `show-values=ALWAYS`, the values are shown, e.g.
    database URLs, passwords, and API keys.


*Egon Teiniker, 2017-2026, GPL v3.0*
