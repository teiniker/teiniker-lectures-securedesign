# Java Truststore

When a client connects to a server via TLS, the server sends its
**certificate**. The client must decide whether it **trusts** this
certificate, i.e. whether the public key in the certificate really
belongs to the server. Otherwise, an attacker could present their own
certificate and perform a **man-in-the-middle attack**.

In Java, this decision is based on a **truststore**: a file containing
the certificates the client trusts.


## Keystore vs. Truststore

Technically, keystore and truststore use the same file format (PKCS12
or the older JKS format) and are managed with the same tool (`keytool`).
They differ in their **content and purpose**:

| Store      | Used by | Contains                                        |
|------------|---------|-------------------------------------------------|
| Keystore   | Server  | Private key + certificate (`PrivateKeyEntry`)   |
| Truststore | Client  | Certificates only, no keys (`trustedCertEntry`) |

* The **keystore** proves the server's own identity. Its private key
    must never leave the server.

* The **truststore** contains public information only. The client uses
    the certificates to verify the server's certificate during the TLS
    handshake. A certificate is accepted if it is contained in the
    truststore, or if it is signed by a certificate authority (CA) whose
    certificate is contained in the truststore.

* The password of a truststore does not protect secrets, but the
    **integrity** of the file: nobody should be able to add their own
    certificate unnoticed.

**Default truststore**: Without further configuration, Java uses the
file `$JAVA_HOME/lib/security/cacerts` (default password `changeit`),
which contains the certificates of the well-known public CAs. This is
sufficient for servers with a CA-signed certificate. For a server with
a **self-signed certificate**, as in our examples, we need our own
truststore which contains the server's certificate.


## Creating a Truststore

The server's keystore `server.jks` (type PKCS12, password `student`)
contains a private key and a self-signed certificate with the alias
`server`:

```
$ keytool -list -keystore server.jks -storepass student

Keystore type: PKCS12
Keystore provider: SUN

Your keystore contains 2 entries

server, Oct 9, 2021, PrivateKeyEntry,
Certificate fingerprint (SHA-256): 68:85:08:A9:DB:3E:15:CD:00:98:D5:...
wildfly, Oct 9, 2021, PrivateKeyEntry,
Certificate fingerprint (SHA-256): 3A:12:D5:13:84:EF:13:EA:A1:9B:70:...
```

**Never copy the server's keystore to the client** as a truststore. It
works, but it distributes the server's private keys to every client.
Instead, export only the certificate and import it into a new
truststore.

**Step 1: Export the certificate from the server's keystore**

```bash
$ keytool -exportcert -alias server -keystore server.jks -storepass student -file server.crt

Certificate stored in file <server.crt>
```

The file `server.crt` contains only the certificate (with the public
key) in the binary **DER** format.

We can inspect the certificate with:

```
$ keytool -printcert -file server.crt

Owner: CN=se, O=lab, C=org
Issuer: CN=se, O=lab, C=org
Serial number: 1105ef50
Valid from: Sat Oct 09 09:33:58 CEST 2021 until: Fri Jan 07 08:33:58 CET 2022
Certificate fingerprints:
     SHA1: E4:3A:8C:FE:03:FA:DF:91:E1:D7:D3:6F:BC:63:53:22:49:E8:87:95
     SHA256: 68:85:08:A9:DB:3E:15:CD:00:98:D5:F2:AA:59:D2:E6:67:63:...
Signature algorithm name: SHA256withRSA
```

Owner and issuer are identical, so it is a **self-signed** certificate.

**Step 2: Import the certificate into the client's truststore**

```bash
$ keytool -importcert -alias server -file server.crt -keystore truststore.jks -storetype PKCS12 -storepass student

...
Trust this certificate? [no]:  yes
Certificate was added to keystore
```

* If `truststore.jks` does not exist, `keytool` **creates** it with the
    given type and password. Otherwise, the certificate is added to the
    existing truststore.

* `keytool` shows the certificate and asks whether we trust it. Before
    answering `yes`, compare the fingerprint with the one of the server's
    keystore. This is the moment where trust is established.

* In scripts, the option `-noprompt` skips the question.

* Since Java 9, PKCS12 is the default keystore type, so `-storetype
    PKCS12` is optional. Note that the file extension `.jks` is only a
    name, the file format is PKCS12.

**Step 3: Verify the truststore**

```
$ keytool -list -keystore truststore.jks -storepass student

Keystore type: PKCS12
Keystore provider: SUN

Your keystore contains 1 entry

server, Dec 8, 2026, trustedCertEntry,
Certificate fingerprint (SHA-256): 68:85:08:A9:DB:3E:15:CD:00:98:D5:...
```

The entry type is `trustedCertEntry` and the fingerprint matches the
server's certificate. The truststore contains no private key.

**Step 4: Use the truststore in the client**

Either via system properties on the command line:

```
$ java -Djavax.net.ssl.trustStore=truststore.jks -Djavax.net.ssl.trustStorePassword=student ...
```

Or programmatically, by creating an `SSLContext` for the `HttpClient`:

```java
KeyStore ts = KeyStore.getInstance("PKCS12");
try (InputStream in = Files.newInputStream(Path.of("truststore.jks")))
{
    ts.load(in, "student".toCharArray());
}

TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
tmf.init(ts);
SSLContext ctx = SSLContext.getInstance("TLS");
ctx.init(null, tmf.getTrustManagers(), new SecureRandom());

HttpClient client = HttpClient.newBuilder()
        .sslContext(ctx)
        .build();
```


## Importing PEM Certificates

**Yes**, a certificate in **PEM** format can be imported into a
truststore too. PEM is simply the DER encoded certificate, Base64
encoded and enclosed in header and footer lines:

```bash
-----BEGIN CERTIFICATE-----
MIIC8TCCAdmgAwIBAgIEEQXvUDANBgkqhkiG9w0BAQsFADApMQwwCgYDVQQGEwNv
...
-----END CERTIFICATE-----
```

`keytool -importcert` detects the format automatically and accepts
both DER and PEM files, so the import command is the same:

```
$ keytool -importcert -alias server -file server.pem -keystore truststore.jks -storepass student
```

PEM is the common format outside the Java world (e.g. OpenSSL, curl,
nginx, Let's Encrypt). Typical ways to get a PEM certificate:

* Export it from a Java keystore with the option `-rfc`:

    ```bash
    $ keytool -exportcert -rfc -alias server -keystore server.jks -storepass student -file server.pem
    ```

* Convert a DER certificate with OpenSSL:

    ```bash
    $ openssl x509 -inform DER -in server.crt -out server.pem
    ```

* Download it from a running server:

    ```bash
    $ openssl s_client -connect localhost:8443 </dev/null \
        | openssl x509 -out server.pem
    ```

    Note that a certificate downloaded over the network could come from
    an attacker. Compare its fingerprint with a trusted source before
    importing it.

Only the certificate is imported. A PEM file may also contain a private
key (`-----BEGIN PRIVATE KEY-----`), which does not belong into a
truststore.


*Egon Teiniker, 2017-2026, GPL v3.0*
