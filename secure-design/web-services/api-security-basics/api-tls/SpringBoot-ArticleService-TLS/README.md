# Example: SpringBoot Transport Layer Security 

## Setup TLS

In order to configure a TLS connector, we have to create a server-side certificate and configure the 
application.properties file.

```
$ cd src/main/resources

$ keytool -genkeypair -keystore server.jks -storepass student -keypass student -keyalg RSA -alias server -dname "cn=se,o=lab,c=org"
```

Change `application.properties`:
```
server.port=8443

server.ssl.key-store=classpath:server.jks
server.ssl.key-store-type=pkcs12
server.ssl.key-store-password=student
server.ssl.key-password=student
server.ssl.key-alias=server
```

Now, we can start the service as a separate process:
```
$ mvn spring-boot:run
```

## Using the Service

### Find Articles

```
$ curl -i -k https://localhost:8443/articles

HTTP/1.1 200
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 07 Oct 2021 13:38:59 GMT

[
    {"id":1,"description":"Design Patterns","price":4295},
    {"id":2,"description":"Effective Java","price":3336}
]
```

```
$ curl -i -k https://localhost:8443/articles/2

HTTP/1.1 200
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 07 Oct 2021 13:39:04 GMT

{"id":2,"description":"Effective Java","price":3336}
```

```
$ curl -i -k https://localhost:8443/articles/99

HTTP/1.1 404
Content-Type: text/plain;charset=UTF-8
Content-Length: 26
Date: Thu, 07 Oct 2021 14:14:49 GMT

Could not find employee 99
```

### Insert an Article
```
$ curl -i -k -X POST https://localhost:8443/articles -H 'Content-type:application/json' -d '{"description": "Microservices Patterns: With examples in Java", "price": 2550}'

HTTP/1.1 200
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 07 Oct 2021 14:17:36 GMT

{"id":3,"description":"Microservices Patterns: With examples in Java","price":2550}
```

### Update an Article
```
$ curl -i -k -X PUT https://localhost:8443/articles/2 -H 'Content-type:application/json' -d '{"description": "Effective Java", "price": 9999}'

HTTP/1.1 200
Content-Type: application/json
Transfer-Encoding: chunked
Date: Thu, 07 Oct 2021 14:20:22 GMT

{"id":2,"description":"Effective Java","price":9999}
```

### Delete an Article
```
$ curl -i -k -X DELETE https://localhost:8443/articles/3

HTTP/1.1 200
Content-Length: 0
Date: Thu, 07 Oct 2021 14:23:30 GMT
```

```
$ curl -i -k https://localhost:8443/articles/3

HTTP/1.1 404
Content-Type: text/plain;charset=UTF-8
Content-Length: 25
Date: Thu, 07 Oct 2021 14:24:05 GMT

Could not find employee 3
```


## Database Access

The service stores its articles in an **H2 in-memory database**. The H2
driver is added as a runtime dependency in the `pom.xml`, together with
`spring-boot-starter-data-jpa`, which provides JPA (Hibernate) and
Spring Data JPA.

### Database Configuration

The database is configured in `application.properties`:

```
# Use the in-memory H2 database
spring.datasource.url=jdbc:h2:mem:testdb
spring.datasource.driverClassName=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=

# JPA/Hibernate settings: use the H2 dialect
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true

# Execute data.sql after Hibernate has created the tables
spring.jpa.defer-datasource-initialization=true
```

* `spring.datasource.url`: `jdbc:h2:mem:testdb` creates a database named
    `testdb` in the memory of the service process. The data is lost when
    the service is stopped.

* `spring.datasource.username` and `spring.datasource.password`: the
    credentials used to connect to the database (`sa` with an empty
    password).

* `spring.jpa.database-platform`: tells Hibernate to generate SQL for H2.

* `spring.jpa.hibernate.ddl-auto=update`: Hibernate creates or updates the
    database tables based on the entity classes at startup.

* `spring.jpa.show-sql` and `spring.jpa.properties.hibernate.format_sql`:
    the generated SQL statements are written to the console in a readable
    format.

* `spring.jpa.defer-datasource-initialization=true`: by default, Spring
    Boot executes `data.sql` **before** Hibernate has created the tables.
    This setting changes the order.


### Entity and Repository

```mermaid
classDiagram
    direction LR

    class Article {
        <<Entity>>
        -id:Long
        -description:String
        -price:long
        +getId() Long
        +getDescription() String
        +getPrice() long
    }

    class ArticleRepository {
        <<interface>>
    }

    class JpaRepository~Article, Long~ {
        <<interface>>
        +findAll() List~Article~
        +findById(id:Long) Optional~Article~
        +save(article:Article) Article
        +existsById(id:Long) boolean
        +deleteById(id:Long) void
    }

    class ArticleController {
        <<RestController>>
        -repository:ArticleRepository
    }

    JpaRepository <|-- ArticleRepository
    ArticleRepository ..> Article
    ArticleController --> ArticleRepository
```

**Article** is a JPA entity (`@Entity`) which is mapped to the table
`article` (`@Table`). Each field is mapped to a column (`@Column`):
`ID`, `DESCRIPTION` and `PRICE`. The primary key `id` is annotated with
`@Id` and `@GeneratedValue(strategy = GenerationType.IDENTITY)`, so the
database generates its value when a new article is stored. Because of
`ddl-auto=update`, Hibernate creates the table from this class.

**ArticleRepository** is an interface which extends
`JpaRepository<Article, Long>`. It does not declare any methods itself:
Spring Data JPA generates an implementation at runtime which provides
the CRUD operations, e.g. `findAll()`, `findById()`, `save()`,
`existsById()` and `deleteById()`. This implementation is injected into
the `ArticleController` using `@Autowired`.

### Initial Data: data.sql

The database is filled with test data by the `src/main/resources/data.sql`
script, which Spring Boot executes at startup:

```
-- Articles
INSERT INTO article (description, price) VALUES ('Design Patterns', 4295);
INSERT INTO article (description, price) VALUES ('Effective Java', 3336);
```

The ids are not part of the `INSERT` statements: the database assigns
them, both for these rows and for articles inserted later via the REST
API.


## References

* [Building REST services with Spring](https://spring.io/guides/tutorials/rest/)
* [Enable HTTPS/SSL in Spring Boot](https://youtu.be/HLSmjZ5vN0w)

* [Apache Maven Resources Plugin](https://maven.apache.org/plugins/maven-resources-plugin/)

*Egon Teiniker, 2017-2026, GPL v3.0*
