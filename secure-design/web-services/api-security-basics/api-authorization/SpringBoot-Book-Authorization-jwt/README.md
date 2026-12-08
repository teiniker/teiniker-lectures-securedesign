# API Security: JWT Authorization

This example secures the Book API with **JSON Web Tokens** (JWT,
RFC 7519). Instead of sending username and password with every request,
the client authenticates **once** and receives a signed token. All
further requests carry only this **bearer token** (RFC 6750):

```
Authorization: Bearer <JWT>
```

The server does not store tokens or sessions. Every request is
authenticated by **validating the token's signature and claims**, and
authorized by the **scopes** contained in the token.


## Overview

```mermaid
%%{init: {"sequence": {"mirrorActors": false}}}%%
sequenceDiagram
    participant client as :̲C̲l̲i̲e̲n̲t̲
    participant token as :̲T̲o̲k̲e̲n̲C̲o̲n̲t̲r̲o̲l̲l̲e̲r̲
    participant bearer as :̲B̲e̲a̲r̲e̲r̲T̲o̲k̲e̲n̲A̲u̲t̲h̲e̲n̲t̲i̲c̲a̲t̲i̲o̲n̲F̲i̲l̲t̲e̲r̲
    participant decoder as :̲J̲w̲t̲D̲e̲c̲o̲d̲e̲r̲
    participant authz as :̲A̲u̲t̲h̲o̲r̲i̲z̲a̲t̲i̲o̲n̲F̲i̲l̲t̲e̲r̲
    participant books as :̲B̲o̲o̲k̲C̲o̲n̲t̲r̲o̲l̲l̲e̲r̲

    Note over client,token: 1. Token issuing (once)
    client->>token: POST /token (Basic student:student)
    Note right of token: BasicAuthenticationFilter<br/>checks credentials
    token->>token: create claims (sub, scope, exp, ...)
    token->>token: sign with HMAC-SHA256 (secret key)
    token-->>client: 200 OK, JWT

    Note over client,books: 2. API access (every request)
    client->>bearer: GET /books (Authorization: Bearer JWT)
    bearer->>decoder: decode(JWT)
    decoder->>decoder: verify signature (HS256 only)
    decoder->>decoder: validate exp, nbf, iss
    decoder-->>bearer: Jwt
    Note right of bearer: invalid token => 401 Unauthorized
    bearer->>authz: Authentication (SCOPE_books:read)
    authz->>authz: check hasAuthority("SCOPE_books:read")
    Note right of authz: missing scope => 403 Forbidden
    authz->>books: findAll()
    books-->>client: 200 OK, books
```


## Token Structure

A JWT consists of three Base64URL encoded parts, separated by dots:

```
<header>.<payload>.<signature>
```

**Header**: The algorithm used to sign the token.

```json
{"alg":"HS256"}
```

**Payload**: The claims, i.e. statements about the authenticated user.

```json
{
  "iss": "https://localhost:8443",
  "sub": "student",
  "iat": 1796737963,
  "exp": 1796738563,
  "jti": "cd23bd83-1323-45f6-aea7-4bb12ab71091",
  "scope": "books:read"
}
```

| Claim   | Meaning                                              |
|---------|------------------------------------------------------|
| `iss`   | Issuer: who created the token (validated)            |
| `sub`   | Subject: the authenticated user                      |
| `iat`   | Issued at (seconds since 1970-01-01)                 |
| `exp`   | Expiration time (validated, 10 minutes after `iat`)  |
| `jti`   | Unique token id                                      |
| `scope` | Permissions granted to the client (space separated)  |

**Signature**: `HMACSHA256(header + "." + payload, secret)`

The header and payload are only **encoded, not encrypted**: everyone
who has the token can read the claims, so never put secrets into a JWT.
The signature guarantees **integrity and authenticity**: any change of
the header or payload makes the signature invalid. Because HS256 uses a
**shared secret**, the same key is used to sign and to verify the token,
so issuer and API must both keep it secret.


## Get a Token

```
$ curl -i -k -X POST https://localhost:8443/token
=> 401 Unauthorized

$ TOKEN=$(curl -s -k -u student:student -X POST https://localhost:8443/token)
$ echo $TOKEN
```

Decode header and payload (e.g. with https://jwt.io).

To verify the signature in jwt.io, paste the secret from
`application.properties` and set the secret encoding to **Base64URL**:

```
ZjlDSwiRVVEHOj59sWfH0Bdd91-XTAnSeCSIM3CgRDI
```

The application decodes the secret the same way
(`Base64.getUrlDecoder()`) and signs with the resulting 32 bytes. With
the default UTF-8 encoding, jwt.io would use the 43 characters as key,
which results in "Invalid Signature".



## Authentication (401 Unauthorized)

```
$ curl -i -k https://localhost:8443/infos
=> 200 OK

$ curl -i -k https://localhost:8443/books
=> 401 Unauthorized
   WWW-Authenticate: Bearer
```

Username and password are only accepted at `/token`:

```
$ curl -i -k -u student:student https://localhost:8443/books
=> 401 Unauthorized
```

A token with a manipulated signature is rejected:

```
$ curl -i -k -H "Authorization: Bearer ${TOKEN}x" https://localhost:8443/books
=> 401 Unauthorized
   WWW-Authenticate: Bearer error="invalid_token", ...Invalid signature
```

After 10 minutes (`jwt.expiration-minutes`) the token expires:

```
=> 401 Unauthorized
   WWW-Authenticate: Bearer error="invalid_token", ...Jwt expired at ...
```


## Authorization (403 Forbidden)

```
$ curl -i -k -H "Authorization: Bearer $TOKEN" https://localhost:8443/books
=> 200 OK

$ curl -i -k -H "Authorization: Bearer $TOKEN" -X DELETE \
    https://localhost:8443/books/<id>
=> 403 Forbidden
   WWW-Authenticate: Bearer error="insufficient_scope", ...
```

With the `books:write` scope, the book can be deleted:

```
$ ADMIN_TOKEN=$(curl -s -k -u admin:admin -X POST https://localhost:8443/token)
$ curl -i -k -H "Authorization: Bearer $ADMIN_TOKEN" -X DELETE \
    https://localhost:8443/books/<id>
=> 204 No Content
```

## Implementation

### TokenController

The `TokenController` is the **token issuer**. It exchanges a verified
username and password for a signed JWT.

```java
@RestController
public class TokenController
{
    // Mapping: user roles => token scopes
    private static final Map<String, String> ROLE_TO_SCOPE = Map.of(
            "ROLE_USER", "books:read",
            "ROLE_ADMIN", "books:write");

    private final JwtEncoder encoder;
    private final String issuer;
    private final long expirationMinutes;
    //...
}
```

* **Dependencies**: The `JwtEncoder` bean (see `SecurityConfig`) and the
    values `jwt.issuer` and `jwt.expiration-minutes` from
    `application.properties` are injected via the constructor.

* **Roles vs. scopes**: Users have roles (`ROLE_USER`, `ROLE_ADMIN`),
    but the token contains scopes (`books:read`, `books:write`). The map
    `ROLE_TO_SCOPE` defines which permissions a role grants. The API only
    knows scopes, so it does not depend on how users and roles are
    managed by the issuer.

```java
@PostMapping("/token")
String token(Authentication authentication)
{
    Instant now = Instant.now();
    //...
}
```

* **Authentication**: When `token()` is called, the user has already
    been authenticated by the `BasicAuthenticationFilter` of the
    `tokenFilterChain`. Spring MVC injects the current `Authentication`
    object from the `SecurityContext`. It contains the username
    (`getName()`) and the roles (`getAuthorities()`). Requests with
    missing or wrong credentials never reach the controller (401).

**Step 1: Map roles to scopes**

```java
String scope = authentication.getAuthorities().stream()
        .map(GrantedAuthority::getAuthority)
        .filter(ROLE_TO_SCOPE::containsKey)
        .map(ROLE_TO_SCOPE::get)
        .sorted()
        .collect(Collectors.joining(" "));
```

The roles are translated into a **space separated list of scopes**,
which is the format defined for the `scope` claim (RFC 8693). Roles
without a mapping are ignored. For `admin` the result is
`"books:read books:write"`.

**Step 2: Create the claims**

```java
JwtClaimsSet claims = JwtClaimsSet.builder()
        .id(UUID.randomUUID().toString())
        .issuer(issuer)
        .subject(authentication.getName())
        .issuedAt(now)
        .expiresAt(now.plus(expirationMinutes, ChronoUnit.MINUTES))
        .claim("scope", scope)
        .build();
```

`JwtClaimsSet` provides builder methods for the registered claims
(`jti`, `iss`, `sub`, `iat`, `exp`) and `claim()` for custom claims
like `scope`. The **expiration time** limits the damage of a stolen
token, because a JWT cannot be revoked.

**Step 3: Create the header**

```java
JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
```

The algorithm must be set **explicitly**, because the `JwtEncoder` uses
RS256 by default. Based on this header, the encoder selects the
`SecretKey` as signing key.

**Step 4: Sign and serialize the token**

```java
return encoder.encode(JwtEncoderParameters.from(header, claims))
        .getTokenValue();
```

`encode()` calculates the HMAC-SHA256 signature over header and payload
and returns a `Jwt` object. `getTokenValue()` returns the compact
serialization `<header>.<payload>.<signature>`, which is sent to the
client as the response body.

Note that this is a simplified token endpoint. An OAuth 2.0
authorization server (RFC 6749) would return a JSON object, e.g.
`{"access_token":"...","token_type":"Bearer","expires_in":600}`.


### SecurityConfig

The `SecurityConfig` defines the users, the cryptographic key, the
encoder and decoder for JWTs, and two filter chains.

**Users**

```java
UserDetails student = User.withUsername("student")
        .password(encoder.encode("student"))
        .roles("USER")
        .build();

UserDetails admin = User.withUsername("admin")
        .password(encoder.encode("admin"))
        .roles("USER", "ADMIN")
        .build();

return new InMemoryUserDetailsManager(student, admin);
```

The users are stored in memory, the passwords are hashed with BCrypt.
They are only used by the token endpoint. Together with the mapping in
the `TokenController`, they result in the following scopes:

| User              | Roles                     | Scopes                   |
|-------------------|---------------------------|--------------------------|
| `student:student` | `ROLE_USER`               | `books:read`             |
| `admin:admin`     | `ROLE_USER`, `ROLE_ADMIN` | `books:read books:write` |

**Secret key**

```java
@Bean
public SecretKey jwtSecretKey(@Value("${jwt.secret}") String secret)
{
    byte[] key = Base64.getUrlDecoder().decode(secret);
    if(key.length < 32)
        throw new IllegalStateException(
            "JWT secret must have at least 256 bits!");
    return new SecretKeySpec(key, "HmacSHA256");
}
```

The secret is read from `application.properties` (or the `JWT_SECRET`
environment variable) and decoded from Base64URL. HS256 requires a key
of **at least 256 bits** (RFC 7518, Section 3.2), so the application
refuses to start with a shorter key. The same `SecretKey` bean is used
by the encoder and the decoder.

**JwtEncoder**

```java
@Bean
public JwtEncoder jwtEncoder(SecretKey key)
{
    return new NimbusJwtEncoder(new ImmutableSecret<>(key));
}
```

`NimbusJwtEncoder` is Spring's wrapper around the Nimbus JOSE + JWT
library. `ImmutableSecret` provides the secret key as a JWK source, from
which the encoder selects the key matching the `alg` header.

**JwtDecoder**

```java
@Bean
public JwtDecoder jwtDecoder(SecretKey key,
                             @Value("${jwt.issuer}") String issuer)
{
    NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key)
            .macAlgorithm(MacAlgorithm.HS256)
            .build();
    // Validate "exp", "nbf" and "iss"
    decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
    return decoder;
}
```

The decoder processes every incoming token in two steps:

* **Signature verification**: The token's signature is recalculated
    with the secret key and compared. `macAlgorithm(MacAlgorithm.HS256)`
    **pins the algorithm**: tokens with a different `alg` header,
    including `"alg":"none"`, are rejected. This prevents algorithm
    confusion attacks, where an attacker chooses the algorithm.

* **Claim validation**: `createDefaultWithIssuer()` checks that the
    token is not expired (`exp`), already valid (`nbf`), and was issued
    by this application (`iss`). A clock skew of 60 seconds is
    tolerated.

If one of these checks fails, the request is rejected with
`401 Unauthorized` and `error="invalid_token"`.

**Filter chains**

Spring Security processes each request with the **first**
`SecurityFilterChain` that matches. `@Order` defines the sequence:

| Order | Bean               | Matches   | Authentication  |
|-------|--------------------|-----------|-----------------|
| 1     | `tokenFilterChain` | `/token`  | Basic (BCrypt)  |
| 2     | `apiFilterChain`   | all other | Bearer JWT      |

```java
@Bean
@Order(1)
public SecurityFilterChain tokenFilterChain(HttpSecurity httpSecurity)
    throws Exception
{
    httpSecurity
            .securityMatcher("/token")
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session
                    .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
            .httpBasic(withDefaults());
    return httpSecurity.build();
}
```

* `securityMatcher("/token")` restricts this chain to the token
    endpoint. Only here are **username and password** accepted.

* `httpBasic()` registers the `BasicAuthenticationFilter`, which checks
    the credentials against the `UserDetailsService`.

```java
@Bean
@Order(2)
public SecurityFilterChain apiFilterChain(HttpSecurity httpSecurity)
    throws Exception
{
    httpSecurity
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session
                    .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                    .requestMatchers(GET, "/infos").permitAll()
                    .requestMatchers(GET, "/books/**")
                        .hasAuthority("SCOPE_books:read")
                    .requestMatchers(DELETE, "/books/**")
                        .hasAuthority("SCOPE_books:write")
                    .anyRequest().denyAll()
            )
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(withDefaults()));
    return httpSecurity.build();
}
```

`oauth2ResourceServer(oauth2 -> oauth2.jwt(...))` configures the API as
an **OAuth 2.0 resource server** and registers the following components:

* `BearerTokenAuthenticationFilter`: Extracts the token from the
    `Authorization: Bearer` header.

* `JwtAuthenticationProvider`: Uses the `JwtDecoder` bean to verify and
    validate the token.

* `JwtAuthenticationConverter`: Maps each value of the `scope` claim to
    an authority with the prefix `SCOPE_`, e.g. `books:read` =>
    `SCOPE_books:read`, and stores a `JwtAuthenticationToken` in the
    `SecurityContext`.

* `BearerTokenAuthenticationEntryPoint`: Responds with
    `401 Unauthorized` and a `WWW-Authenticate: Bearer` header if the
    token is missing or invalid.

* `BearerTokenAccessDeniedHandler`: Responds with `403 Forbidden` and
    `error="insufficient_scope"` if the token is valid but does not
    contain the required scope.

The **authorization rules** are then checked against the `SCOPE_`
authorities:

| Request            | Rule                |
|--------------------|---------------------|
| `GET /infos`       | public              |
| `GET /books/**`    | `SCOPE_books:read`  |
| `DELETE /books/**` | `SCOPE_books:write` |
| others             | denied              |

`anyRequest().denyAll()` follows the principle of **default deny**:
every endpoint which is not explicitly allowed is forbidden.

Both chains use the same settings for state and CSRF:

* `SessionCreationPolicy.STATELESS`: No HTTP session is created, every
    request must carry its own credentials (password or token).

* `csrf.disable()`: CSRF attacks rely on credentials which the browser
    sends automatically (e.g. session cookies). A bearer token is added
    explicitly by the client, so CSRF protection is not needed.

## Security Notes

* The HMAC secret (`jwt.secret`) must have **at least 256 bits** and
    is stored **Base64URL encoded** (RFC 4648, Section 5). Generate a new
    one with `openssl rand 32 | basenc --base64url | tr -d '='`. The
    value in `application.properties` is a demo value, in production set
    the `JWT_SECRET` environment variable.

* The `JwtDecoder` **accepts only HS256**, so tokens with `"alg":"none"`
    or another algorithm are rejected.

* The `JwtDecoder` validates the **signature**, `exp`, `nbf`, and `iss`.

* The API is **stateless**: no HTTP session, no cookies, so CSRF
    protection is not needed.

* A JWT **cannot be revoked** before it expires, so keep its lifetime
    short.

* Tokens are **bearer tokens**: whoever has the token can use it, so they
    must **only be sent over TLS**.

*Egon Teiniker, 2017-2026, GPL v3.0*