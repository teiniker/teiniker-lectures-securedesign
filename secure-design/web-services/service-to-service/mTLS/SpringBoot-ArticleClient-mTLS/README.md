# Example: Spring Boot mTLS Client with SSL Bundles

This client accesses the `SpringBoot-ArticleService-mTLS` service, which
requires **mutual TLS** (`server.ssl.client-auth=need`).

It does the same as `HttpClient-TLS-ArticleService-mTLS`, but instead of
building the `SSLContext` by hand, it uses two Spring features:

* **SSL bundles** (Spring Boot 3.1+): keys and certificates are
    configured in `application.properties`, Spring Boot creates the
    `SSLContext`.

* **Declarative HTTP interfaces** (Spring 6+): a remote service is
    described by a Java interface, Spring generates the implementation.

The result is a client without any TLS or HTTP code.


## Comparison

| Task                    | HttpClient (manual)     | Spring Boot SSL bundle   |
|-------------------------|-------------------------|--------------------------|
| Client key + cert       | `client.p12` (OpenSSL)  | PEM files used directly  |
| Trusted server cert     | `truststore.jks`        | PEM file used directly   |
| `SSLContext`            | Java code               | Configuration            |
| HTTP requests           | `HttpRequest` builder   | Interface methods        |
| JSON mapping            | Manual (strings)        | Jackson (`record`)       |


## SSL Bundle Configuration

The certificates are stored in `src/main/resources/certs`:

| File          | Content                                  |
|---------------|------------------------------------------|
| `client.crt`  | Client certificate (PEM)                 |
| `privkey.pem` | Client private key (PEM)                 |
| `server.crt`  | Trusted server certificate (PEM)         |

`client.crt` and `privkey.pem` are the same files the `curl` client of
the service uses. `server.crt` was exported from the server's keystore:

```
$ keytool -exportcert -rfc -alias server \
    -keystore ../SpringBoot-ArticleService-mTLS/src/main/resources/server.jks \
    -storepass student -file src/main/resources/certs/server.crt
```

In `application.properties`, these files are combined into an **SSL
bundle** named `client`:

```properties
# Client identity: private key + certificate (sent to the server)
spring.ssl.bundle.pem.client.keystore.certificate=classpath:certs/client.crt
spring.ssl.bundle.pem.client.keystore.private-key=classpath:certs/privkey.pem
# Trusted server certificate
spring.ssl.bundle.pem.client.truststore.certificate=classpath:certs/server.crt

# Use the bundle for all auto-configured RestClient/RestTemplate builders
spring.http.client.ssl.bundle=client
```

* `spring.ssl.bundle.pem.<name>.keystore` defines the client's
    identity, `spring.ssl.bundle.pem.<name>.truststore` the trusted
    certificates. Spring Boot creates the `KeyManager`, `TrustManager`,
    and `SSLContext` from these files.

* For keystore files, use `spring.ssl.bundle.jks.<name>` instead of
    `spring.ssl.bundle.pem.<name>`.

* `spring.http.client.ssl.bundle=client` applies the bundle to **every**
    `RestClient.Builder` injected by Spring. This is useful when a
    service calls many other services with the same identity.

* Alternatively, a bundle can be applied to a single client:

    ```java
    builder.apply(ssl.fromBundle("client"))   // RestClientSsl ssl
    ```

The server can use the same mechanism: `server.ssl.bundle=<name>`.


## Implementation

**Data transfer object** (`Article`):

```java
public record Article(Long id, String description, long price)
{
}
```

Jackson maps the JSON response `{"id":1,"description":"Design
Patterns","price":4295}` to an `Article` record.

**Declarative HTTP interface** (`ArticleClient`):

```java
@HttpExchange(url = "/articles", accept = "application/json")
public interface ArticleClient
{
    @GetExchange
    List<Article> findAll();

    @GetExchange("/{id}")
    Article findById(@PathVariable Long id);

    @PostExchange
    Article insert(@RequestBody Article article);

    @PutExchange("/{id}")
    Article update(@PathVariable Long id, @RequestBody Article article);

    @DeleteExchange("/{id}")
    ResponseEntity<Void> delete(@PathVariable Long id);
}
```

The interface describes the remote API, similar to a `@RestController`
on the server side. Error responses are mapped to exceptions, e.g.
`404 Not Found` to `HttpClientErrorException.NotFound`.

**Configuration** (`ClientConfig`):

```java
@Bean
public RestClient articleRestClient(RestClient.Builder builder,
                                    @Value("${article-service.url}") String url)
{
    return builder
            .baseUrl(url)
            .build();
}

@Bean
public ArticleClient articleClient(RestClient articleRestClient)
{
    HttpServiceProxyFactory factory = HttpServiceProxyFactory
            .builderFor(RestClientAdapter.create(articleRestClient))
            .build();
    return factory.createClient(ArticleClient.class);
}
```

* The injected `RestClient.Builder` is already configured with the SSL
    bundle, so the `RestClient` uses mTLS without any further code.

* `HttpServiceProxyFactory` generates an implementation of the
    `ArticleClient` interface, which sends its requests via the
    `RestClient`.

* For **another service**, we only need another interface and another
    pair of beans, the TLS configuration is shared.

**Usage**:

```java
@Autowired
private ArticleClient client;

Article article = client.findById(1L);
```

**Hostname verification**: The server certificate (`CN=se`) does not
match `localhost`, so the application disables the hostname
verification of the JDK `HttpClient` (compare with `curl -k`):

```java
System.setProperty(
    "jdk.internal.httpclient.disableHostnameVerification", "true");
```

The proper fix is a server certificate with a matching Subject
Alternative Name, e.g. `keytool -genkeypair ... -ext SAN=dns:localhost`.


## Run the Client

Start the service first:

```
$ cd ../SpringBoot-ArticleService-mTLS
$ mvn spring-boot:run
```

The application lists all articles on startup:

```
$ mvn spring-boot:run
...
>> Article[id=1, description=Design Patterns, price=4295]
>> Article[id=2, description=Effective Java, price=3336]
```

The tests in `ArticleClientTest` call all operations of the service:

```
$ mvn test
```

**Without client certificate**

The test `testWithoutClientCertificate()` creates a `RestClient` which
uses only the truststore of the SSL bundle, without key managers. The
server aborts the TLS handshake:

```
javax.net.ssl.SSLHandshakeException: (certificate_required)
    Received fatal alert: certificate_required
```

**Without SSL bundle**

Without `spring.http.client.ssl.bundle`, the client uses Java's default
truststore (`cacerts`), which does not contain the self-signed server
certificate:

```
javax.net.ssl.SSLHandshakeException: (certificate_unknown)
    PKIX path building failed: ...
    unable to find valid certification path to requested target
```


## Security Notes

* `privkey.pem` is the client's **private key**. In a real project, it
    must be protected and never be committed to a repository. Instead
    of `classpath:`, use a file path (e.g. `file:/etc/certs/privkey.pem`)
    provided by the runtime environment.

* With `spring.ssl.bundle.pem.client.reload-on-update=true`, Spring
    Boot reloads the bundle when the certificate files change
    (see also `spring.ssl.bundle.watch.file.quiet-period`). This
    supports short-lived certificates which are rotated automatically.


## References

* Spring Boot Reference: SSL
    (https://docs.spring.io/spring-boot/reference/features/ssl.html)

* Spring Framework Reference: REST Clients, HTTP Interface
    https://docs.spring.io/spring-framework/reference/integration/rest-clients.html


*Egon Teiniker, 2017-2026, GPL v3.0*
