# Transmitting Data via the Client

Sometimes data is passed as **hidden form fields** via the client. 
Hidden fields are included in the request like normal input data.

## Build and Run

We build and run the application like any Spring-Boot application:

```bash
$ mvn spring-boot:run 
```

## Accessing the Web Application

The running web application can be accessed by a browser: 
```
URL: https://localhost:8443/index.html
```

## Manipulating Hidden Fields

The hidden input fields are part of an HTML form and will be submitted
like regular input fields:

```HTML
    <input type="hidden" name="data" value="28a76cd5ef9031c0"/>
    <input type="hidden" name="role" value="user"/>
    <input type="hidden" name="hmac" value="c7a9a8e52ca5aa4e...6bb2d"/>
```

To modify the hidden fields, we can:

A) Use the **browser's web development tools** to modify the page:
```HTML
   <input type="hidden" name="role" value="admin"/>
```

B) Use an **interception proxy** to modify and send again the HTTP request:
```
POST https://localhost:8443/controller HTTP/1.1
host: localhost:8443
User-Agent: Mozilla/5.0 (X11; Linux x86_64; rv:102.0) Gecko/20100101 Firefox/102.0
Accept: text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8
Accept-Language: en-US,en;q=0.5
Referer: https://localhost:8443/index.html
Content-Type: application/x-www-form-urlencoded
Content-Length: 46
Origin: https://localhost:8443
Connection: keep-alive

data=28a76cd5ef9031c0&role=user&hmac=c7a9a8e52ca5aa4e...6bb2d&id=7&username=homer&password=moreduffbeer%21%21
```

C) Use another client:

```bash
$ curl -ki -X POST -d 'data=28a76cd5ef9031c0&role=admin&hmac=c7a9a8e52ca5aa4e...6bb2d&id=7&username=homer&password=moreduffbeer%21%21' https://localhost:8443/controller
```

In this example, all of these manipulations are detected by the server
and the request is rejected with `400 Bad Request`.


## Protecting Hidden Fields with an HMAC

We cannot prevent a user from modifying hidden fields, but we can
**detect** it. The server calculates a **Hash-based Message Authentication
Code (HMAC)** over the hidden fields and sends it in another hidden field.
Without the secret key, the client cannot calculate a valid HMAC for
modified values.

```mermaid
%%{init: {"sequence": {"mirrorActors": false}}}%%
sequenceDiagram
    participant browser as :̲B̲r̲o̲w̲s̲e̲r̲
    participant controller as :̲U̲s̲e̲r̲C̲o̲n̲t̲r̲o̲l̲l̲e̲r̲
    participant hmac as :̲H̲m̲a̲c̲S̲e̲r̲v̲i̲c̲e̲

    browser ->> controller: GET /index.html
    controller ->> hmac: calculate(data, role)
    hmac -->> controller: hmac
    controller -->> browser: index.html (data, role, hmac)
    browser ->> controller: POST /controller (id, ..., data, role, hmac)
    controller ->> hmac: verify(data, role, hmac)
    hmac -->> controller: true / false
    controller -->> browser: 200 display.html / 400 invalid.html
```

### Secret Key

The secret key (256 bit, Base64 encoded) is stored in
`application.properties`:

```properties
hmac.secret-key=my9MJLPjtSATVEwtLQb8MaR5PEL0T9V0nsdjylTWFHM=
```

A new key can be generated with:

```bash
$ openssl rand -base64 32
```

Note that storing a secret key in a configuration file that is checked into
a repository is only acceptable for a demo. In production, the key should
be passed in via an environment variable (Spring maps `HMAC_SECRETKEY` to
`hmac.secret-key`) or a secrets manager.

### Calculating the HMAC

The `HmacService` reads the key and calculates an `HmacSHA256` over the
hidden fields:

```Java
    public HmacService(@Value("${hmac.secret-key}") String base64Key)
    {
        byte[] keyBytes = Base64.getDecoder().decode(base64Key);
        if(keyBytes.length < MIN_KEY_LENGTH)
            throw new IllegalArgumentException(
                "hmac.secret-key must be at least " + MIN_KEY_LENGTH + " bytes!");
        this.key = new SecretKeySpec(keyBytes, ALGORITHM);
    }

    public String calculate(LinkedHashMap<String, String> fields)
    {
        String message = fields.entrySet().stream()
            .map(e -> encode(e.getKey()) + "=" + encode(e.getValue()))
            .collect(Collectors.joining("&"));
        try
        {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            byte[] hmac = mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hmac);
        }
        catch(GeneralSecurityException e)
        {
            throw new IllegalStateException("Can't calculate HMAC!", e);
        }
    }
```

* The HMAC is calculated over **names and values** of all hidden fields,
    e.g. `data=28a76cd5ef9031c0&role=user`.
* Names and values are **URL encoded**, so that a `&` or `=` inside a
    value cannot shift the boundary between two fields.
* The fields are always used in the **same order** (`LinkedHashMap`).
* A `Mac` object is not thread-safe, so we create a new one for each call.

### Verifying the HMAC

When the form is submitted, the server calculates the HMAC again and
compares it with the received one. `MessageDigest.isEqual()` compares in
**constant time** to prevent timing attacks:

```Java
    public boolean verify(LinkedHashMap<String, String> fields, String receivedHmac)
    {
        if(receivedHmac == null)
            return false;
        byte[] expected = calculate(fields).getBytes(StandardCharsets.US_ASCII);
        byte[] received = receivedHmac.toLowerCase().getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(expected, received);
    }
```

The `UserController` verifies the hidden fields **before** using them:

```Java
        if(!hmacService.verify(hiddenFields(data, role), hmac))
        {
            logger.warn("Invalid HMAC: hidden fields have been manipulated!");
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return "invalid";
        }
```

Because the server has to insert the HMAC, `index.html` is now a Thymeleaf
template, which is returned by the `UserController` for `GET /index.html`.

### Limitations

* An HMAC protects the **integrity**, not the **confidentiality** of the
    hidden fields. The user can still read the values.
* The HMAC does not prevent **replay**: a valid combination of hidden
    fields and HMAC can be sent again, also by another user. To prevent
    this, we would have to include e.g. the session ID or an expiry
    timestamp in the HMAC.
* The visible input fields (`id`, `username`, `password`) are not
    protected by the HMAC and still need **input validation** on the
    server.


## Alternative Solutions

An HMAC can only **detect** manipulated hidden fields. Depending on the
requirements, there are better solutions for this problem.

### Keep the Data on the Server

The best solution is to **not transmit the data via the client** at all.
If the data never leaves the server, it cannot be manipulated.

* **HTTP session**: When the form is rendered, the data is stored in the
    session. When the form is submitted, the data is read from the session
    and not from the request:

    ```Java
    @GetMapping({"/", "/index.html"})
    public String showForm(HttpSession session)
    {
        session.setAttribute("data", "28a76cd5ef9031c0");
        return "index";
    }

    @PostMapping("/controller")
    public String addUser(@RequestParam(name="id") int id,
                          @RequestParam(name="username") String username,
                          @RequestParam(name="password") String password,
                          HttpSession session, Model model)
    {
        String data = (String) session.getAttribute("data");
        // ...
    }
    ```

* **Database or cache**: The state is stored on the server and the client
    only gets a random reference ID (like a session ID). Without the
    server's records, this ID is worthless.

* **Security-relevant values**, such as `role`, should never be part of a
    form. They belong to the authenticated user, e.g. Spring Security's
    `Authentication` object (see `access-control/SpringBoot-MVC-Login`).

The drawback is that the server has to keep state. In a horizontally
scaled system, we need sticky sessions or a shared session store (e.g.
Spring Session with Redis).

### Use a Standard Token Format

If the data must be transmitted via the client (e.g. in a stateless
system), we should use a well-tested standard format and library instead
of a hand-made HMAC:

* **JWS** (JSON Web Signature, signed JWT): Protects the **integrity** of
    the data and has standard claims for the expiry time (`exp`) and the
    audience (`aud`). Library: Nimbus JOSE+JWT.

* **JWE** (JSON Web Encryption) or **AEAD** (Authenticated Encryption with
    Associated Data, e.g. AES-GCM): Also protects the **confidentiality**,
    so the user cannot even read the values. Library: Google Tink.

### Improve the HMAC

If we keep the HMAC solution, we should close its gaps (see Limitations)
by adding the following values to the HMAC calculation:

* The **session ID** or the **username**: the hidden fields are only
    valid for this user.
* An **expiry timestamp**: the hidden fields are only valid for a limited
    time. The timestamp is sent as another hidden field.
* The **purpose**, e.g. the form name or the target URL: the hidden fields
    cannot be reused for another form.

```Java
    LinkedHashMap<String, String> fields = new LinkedHashMap<>();
    fields.put("data", data);
    fields.put("role", role);
    fields.put("session", session.getId());
    fields.put("expires", expires);    // also sent as a hidden field
    fields.put("action", "/controller");
```

#### Key ID and Key Rotation

Secret keys should be replaced from time to time (**key rotation**), and
immediately if a key may have leaked. Without further information, the
server only knows its current key. After a key change, every form which
was rendered with the old key and is still open in a browser would be
rejected.

A **key ID** solves this problem. It is a short label that identifies the
key which was used to calculate the HMAC. The server sends it in another
hidden field together with the HMAC:

```HTML
    <input type="hidden" name="kid"  value="2026-12"/>
    <input type="hidden" name="hmac" value="c7a9a8e52ca5aa4e...6bb2d"/>
```

The server stores a small set of keys, e.g. in `application.properties`:

```properties
hmac.keys.2026-11=...old key...
hmac.keys.2026-12=...current key...
hmac.current-key-id=2026-12
```

* **Calculating**: The server always uses the current key and puts its
    ID into the form.
* **Verifying**: The server reads the `kid` field, looks up the
    corresponding key, and verifies the HMAC with this key.
* **Retiring**: After a transition period (e.g. the maximum lifetime of a
    form), the old key is removed. Forms which were rendered with this key
    are no longer accepted.

Note the following security aspects:

* The key ID is **not secret**. It only tells the server which key to use.
* The server must only accept key IDs from its **own list of keys**. An
    unknown key ID is rejected, and the client must never be able to
    supply the key itself.
* The key ID should also be **part of the HMAC calculation**, so that it
    cannot be changed unnoticed.

The same concept is used in JSON Web Tokens (JWT), where the header field
`kid` identifies the key used to sign the token.


## References

* Dafydd Stuttard, Marcus Pinto. **The Web Application Hacker’s Handbook**. Wiley, 2nd Edition, 2011
    * Chapter 5: Bypassing Client-Side Controls

*Egon Teiniker, 2017-2026, GPL v3.0*