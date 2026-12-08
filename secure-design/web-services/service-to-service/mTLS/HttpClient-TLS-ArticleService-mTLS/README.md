# Example: mTLS Client for the ArticleService API

This Java client accesses the `SpringBoot-ArticleService-mTLS` service,
which requires **mutual TLS** (`server.ssl.client-auth=need`).

With regular TLS, only the server proves its identity with a
certificate. With **mTLS**, the client must present a certificate too.
Therefore, the client needs two files:

| File             | Content                           | Authenticates |
|------------------|-----------------------------------|---------------|
| `truststore.jks` | Server certificate (trusted)      | the server    |
| `client.p12`     | Client private key + certificate  | the client    |

Both files are PKCS12 keystores with the password `student`.


## Setup

### Truststore: Trust the Server

We export the server's certificate from the server's keystore and
import it into the client's truststore (see also
`api-clients/truststore/README.md`):

```
$ keytool -exportcert -alias server \
    -keystore ../SpringBoot-ArticleService-mTLS/src/main/resources/server.jks \
    -storepass student -file server.crt

$ keytool -importcert -alias server -file server.crt \
    -keystore truststore.jks -storetype PKCS12 -storepass student

$ keytool -list -keystore truststore.jks -storepass student
...
server, Dec 8, 2026, trustedCertEntry,
Certificate fingerprint (SHA-256): F3:09:07:2B:C2:A4:7D:7B:DA:FE:58:D8:...
```

The truststore must contain the **current** server certificate. If the
server's key pair is regenerated, the truststore must be updated too.


### Keystore: Authenticate the Client

The client uses the same key pair as the `curl` client of the service
(`client/privkey.pem` and `client/client.crt`). The server already
trusts this certificate, because it was imported into the server's
keystore with the alias `client`.

Java's `KeyManagerFactory` cannot read PEM files directly, so we combine
the private key and the certificate into a **PKCS12 keystore** using
OpenSSL:

```
$ openssl pkcs12 -export -inkey client/privkey.pem -in client/client.crt \
    -name client -out client.p12 -passout pass:student

$ keytool -list -keystore client.p12 -storepass student
...
client, Dec 8, 2026, PrivateKeyEntry,
Certificate fingerprint (SHA-256): BB:92:EB:AD:06:99:CA:3B:37:39:B0:34:...
```

The fingerprint matches the `client` entry in the server's keystore.

Note that `client.p12` and `client/privkey.pem` contain the client's
**private key**. In a real project, they must be protected and never be
committed to a repository.


## Implementation

The `SSLContext` is created in `HttpRequestsBase`. Compared to the TLS
client, a `KeyManager` is added, which provides the client certificate
during the TLS handshake:

```java
// Truststore: which server certificates do we trust?
KeyStore ts = loadKeyStore(trustStorePath, trustStorePassword);
TrustManagerFactory tmf = TrustManagerFactory.getInstance(
        TrustManagerFactory.getDefaultAlgorithm());
tmf.init(ts);

// Keystore: which private key and certificate do we use to
// authenticate ourselves (client certificate)?
KeyStore ks = loadKeyStore(keyStorePath, keyStorePassword);
KeyManagerFactory kmf = KeyManagerFactory.getInstance(
        KeyManagerFactory.getDefaultAlgorithm());
kmf.init(ks, keyStorePassword.toCharArray());

SSLContext ctx = SSLContext.getInstance("TLS");
ctx.init(kmf.getKeyManagers(), tmf.getTrustManagers(), new SecureRandom());
```

* The `TrustManager` verifies the server's certificate.

* The `KeyManager` selects the client's private key and certificate
    when the server sends a `CertificateRequest`. The private key is
    used to sign the handshake, which proves that the client owns the
    certificate.

* If `null` is passed instead of the key managers, the client has no
    certificate and behaves like a plain TLS client.

Alternatively, the same configuration can be set via system properties:

```
-Djavax.net.ssl.trustStore=truststore.jks
-Djavax.net.ssl.trustStorePassword=student
-Djavax.net.ssl.keyStore=client.p12
-Djavax.net.ssl.keyStorePassword=student
```

The `SSLContext` is passed to the `HttpClient`:

```java
SSLContext ssl = sslContext(TRUSTSTORE_PATH, TRUSTSTORE_PASSWORD,
        KEYSTORE_PATH, KEYSTORE_PASSWORD);
client = HttpClient.newBuilder()
        .sslContext(ssl)
        .build();
```

The server certificate's CN (`se`) does not match `localhost`, so the
tests disable the hostname verification (compare with `curl -k`):

```java
System.setProperty(
    "jdk.internal.httpclient.disableHostnameVerification", "true");
```


## Requests

Start the service first:

```
$ cd ../SpringBoot-ArticleService-mTLS
$ mvn spring-boot:run
```

Then run the tests:

```
$ mvn test
```

Each test method shows the equivalent `curl` command, e.g.:

```
$ curl -i -k --key client/privkey.pem --cert client/client.crt \
    https://localhost:8443/articles/1
```

**Without client certificate**

The test `testWithoutClientCertificate()` uses an `SSLContext` without
key managers. The server aborts the TLS handshake, before any HTTP
request is sent:

```
javax.net.ssl.SSLHandshakeException: (certificate_required)
    Received fatal alert: certificate_required
```

This is the same behavior as with `curl` without `--key` and `--cert`:

```
$ curl -i -k https://localhost:8443/articles
curl: (56) OpenSSL SSL_read: ... tlsv13 alert certificate required
```

**With client certificate**

All other tests send their requests with the client certificate and
receive regular HTTP responses (`200 OK`, `404 Not Found`).


*Egon Teiniker, 2016-2026, GPL v3.0*
