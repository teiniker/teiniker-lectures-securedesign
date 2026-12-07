# Example: SpringBoot BookService with TLS

## Setup TLS

To enable a TLS connector, we have to create a server-side certificate and
configure Spring Boot to use it.

```
$ cd src/main/resources

$ keytool -genkeypair -keystore server.jks -storepass student \
    -keypass student -keyalg RSA -alias server -dname "cn=se,o=lab,c=org"
```

Configure `src/main/resources/application.properties`:

```
server.port=8443

server.ssl.key-store=classpath:server.jks
server.ssl.key-store-type=pkcs12
server.ssl.key-store-password=student
server.ssl.key-password=student
server.ssl.key-alias=server
```

Now, we can start the service:

```
$ mvn spring-boot:run
```

## Using the Service

The `-k` option tells `curl` to accept the self-signed server certificate.

### Find Books

```
$ curl -ik https://localhost:8443/books
```

```
$ curl -ik https://localhost:8443/books/2
```

Requesting a book that does not exist:

```
$ curl -ik https://localhost:8443/books/666
```

### Insert a Book

```
$ curl -ik -X POST https://localhost:8443/books \
    -H 'Content-type:application/json' \
    -d '{"author":"Robert C. Martin","title":"Clean Code",
         "isbn":"978-0132350884"}'
```

### Update a Book

```
$ curl -ik -X PUT https://localhost:8443/books/1 \
    -H 'Content-type:application/json' \
    -d '{"author":"Joshua Bloch","title":"Effective Java, 2nd Edition",
         "isbn":"978-0134685991"}'
```

### Delete a Book

```
$ curl -ik -X DELETE https://localhost:8443/books/2
```

*Egon Teiniker, 2017-2026, GPL v3.0*