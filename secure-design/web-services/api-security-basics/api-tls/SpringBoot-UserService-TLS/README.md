# Example: SpringBoot UserService with TLS

## Setup TLS

To enable a TLS connector, we have to generate a keystore file containing
a server-side key pair and certificate, and configure Spring Boot to use it.

```
$ cd src/main/resources

$ keytool -genkey -keyalg RSA -alias spring -keystore keystore.jks \
    -storepass student -validity 365 -keysize 4096 -storetype pkcs12
```

Configure `src/main/resources/application.properties`:

```
server.port=8443

server.ssl.key-store-type=pkcs12
server.ssl.key-store=classpath:keystore.jks
server.ssl.key-store-password=student
server.ssl.key-password=student
server.ssl.key-alias=spring
```

Now, we can start the service:

```
$ mvn spring-boot:run
```

## Using the Service

The `-k` option tells `curl` to accept the self-signed server certificate.

### Find a User

```
$ curl -i -k -X GET https://localhost:8443/users/2

HTTP/1.1 200
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 29 Oct 2020 13:46:58 GMT

{"id":2,"username":"marge","password":"xCSuPDv2U6I5jEO1wqvEQ/jPYhY="}
```

### Find all Users

```
$ curl -i -k -X GET https://localhost:8443/users

HTTP/1.1 200
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 29 Oct 2020 13:47:21 GMT

[
    {"id":1,"username":"homer","password":"ijD8qepbRnIsva0kx0cKRCcYysg"},
    {"id":2,"username":"marge","password":"xCSuPDv2U6I5jEO1wqvEQ/jPYhY="},
    {"id":3,"username":"bart","password":"Ls4jKY8G2ftFdy/bHTgIaRjID0Q="},
    {"id":4,"username":"lisa","password":"xO0U4gIN1F7bV7X7ovQN2TlSUF4="}
]
```

*Egon Teiniker, 2017-2026, GPL v3.0*