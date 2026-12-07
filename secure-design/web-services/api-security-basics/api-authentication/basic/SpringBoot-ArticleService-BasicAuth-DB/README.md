# SpringBoot Basic Authentication with a User Database

## Access the REST Service

Let's run the example:
```
$ mvn spring-boot:run
```

First, when we access the service **without authentication** we get a **401 Unauthorized** response message.
```
$ curl -i -k https://localhost:8443/articles

HTTP/1.1 401 
WWW-Authenticate: Basic realm="Realm"
Content-Type: application/json
Date: Fri, 15 Oct 2021 19:06:27 GMT

{"timestamp":"2021-10-15T19:06:27.008+00:00","status":401,"error":"Unauthorized","path":"/articles"}
```

Using the `--user` or `-u` parameter of `curl`, we can send a request with Basic Authentication.

```
$ curl -i -k -u homer:homer https://localhost:8443/articles

HTTP/1.1 200 
Strict-Transport-Security: max-age=31536000 ; includeSubDomains
Content-Type: application/json
Date: Sat, 16 Oct 2021 07:18:26 GMT

[{"id":1,"description":"Design Patterns","price":4295},{"id":2,"description":"Effective Java","price":3336}]
```

In the request message, we can see the additional HTTP header:

```
$ curl -v -k -u homer:homer https://localhost:8443/articles

GET /articles HTTP/1.1
Host: localhost:8443
Authorization: Basic aG9tZXI6aG9tZXI=
User-Agent: curl/7.74.0
Accept: */*
```

When we use a **base64 decoder** we can see that `aG9tZXI6aG9tZXI=` contains the username and the password.

```
$ echo 'aG9tZXI6aG9tZXI=' | base64 --decode
```


## Setup HTTP Basic Authentication

We use the **Spring Security** module to realize Basic Authentication.
Thus, we include a dependency to `pom.xml`:

```
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-security</artifactId>
    </dependency>
	<dependency>
	    <groupId>org.springframework.security</groupId>
	    <artifactId>spring-security-config</artifactId>
	</dependency>
```

Now we can add a `SecurityConfig` class. All security related settings can be found there:

```Java 
    @Bean
    public PasswordEncoder passwordEncoder()
    {
        return new BCryptPasswordEncoder();
    }
```

Let's break down the code snippet step by step:

```java
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}
```

The code creates a bean that returns a `BCryptPasswordEncoder`. This bean can then 
be injected into any component of your Spring application that requires password 
encoding (for example, when registering a new user or authenticating an existing one). 
By doing so, it centralizes the configuration of password encoding, ensuring 
consistency and security across your application.

* **PasswordEncoder**:  
  In Spring Security, the `PasswordEncoder` interface defines the contract for 
  encoding passwords. It provides methods to:
  * **Encode a password:** Convert a plaintext password into a hashed format.
  * **Verify a password:** Compare a plaintext password against a stored hashed 
  password to check if they match.

* **BCryptPasswordEncoder:**  
  This is a concrete implementation of the `PasswordEncoder` interface that uses 
  the BCrypt hashing function.
  BCrypt is widely regarded as a secure way to hash passwords because it incorporates 
  a salt (a random value added to the password before hashing) and is adaptive. 
  The adaptive nature means you can increase the work factor (i.e., computational cost) 
  over time as hardware improves, making brute-force attacks more difficult.


```Java 
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception
    {
        http.csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
            .httpBasic(Customizer.withDefaults());

        return http.build();
    }
```

The method is named `securityFilterChain()` and returns a `SecurityFilterChain`. 
This object encapsulates the **filter chain used by Spring Security to process and 
secure HTTP requests**.

The method takes an `HttpSecurity` object as a parameter. Spring automatically provides 
this object, which serves as a **builder for configuring web-based security**.

* **CSRF (Cross-Site Request Forgery)**:
  CSRF is a security measure that helps prevent unwanted actions on behalf of an 
  authenticated user.

  In this configuration, **CSRF protection is disabled**. This might be appropriate 
  for stateless applications (like REST APIs) or where CSRF protection is handled 
  differently.

* **Authenticate HTTP Requests**:
  This line configures how HTTP requests are authenticated.
  * `.anyRequest().authenticated()`:
  This specifies that **every incoming HTTP request must be authenticated**. 

* **HTTP Basic Authentication**:
  This line sets up HTTP Basic authentication, a simple authentication scheme built 
  into the HTTP protocol.
  * `Customizer.withDefaults()`:
    This applies the default configuration for HTTP Basic authentication. 
    With HTTP Basic, the client must send an Authorization header with each request, 
    which includes a Base64-encoded username and password.

* **Building the Filter Chain**:
  The `build()` method finalizes the configuration and returns the 
  `SecurityFilterChain` object.

  The constructed `SecurityFilterChain` is then registered as a bean in the 
  Spring context. Spring Security uses this bean to apply the defined security 
  rules to all incoming HTTP requests.

## Read User Credentials from a Database

Instead of hardcoding the users in the `SecurityConfig` class, the user
credentials are stored in the database table `user_account`.

```mermaid
classDiagram
    direction LR

    class UserDetailsService {
        <<interface>>
        +loadUserByUsername(username:String) UserDetails
    }

    class DatabaseUserDetailsService {
        <<Service>>
        -repository:UserAccountRepository
        +loadUserByUsername(username:String) UserDetails
    }

    class UserAccountRepository {
        <<interface>>
        +findByUsername(username:String) Optional~UserAccount~
    }

    class UserAccount {
        <<Entity>>
        -id:Long
        -username:String
        -password:String
        -role:String
    }

    UserDetailsService <|.. DatabaseUserDetailsService
    DatabaseUserDetailsService --> UserAccountRepository
    UserAccountRepository ..> UserAccount
```

### Entity: UserAccount

```Java
@Entity
@Table(name="user_account")
public class UserAccount implements Serializable
{
    @Id
    @Column(name="ID")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="USERNAME", unique = true, nullable = false)
    private String username;

    // BCrypt hash of the password (never the plaintext password)
    @Column(name="PASSWORD", nullable = false)
    private String password;

    @Column(name="ROLE", nullable = false)
    private String role;
    // ...
}
```

The `UserAccount` entity is mapped to the table `user_account`. Because of
`spring.jpa.hibernate.ddl-auto=update`, Hibernate creates this table at
startup:

```
create table user_account (
    id bigint generated by default as identity,
    password varchar(255) not null,
    role varchar(255) not null,
    username varchar(255) not null,
    primary key (id)
)
```

* **USERNAME**: The username must be unique, because it is used to look
    up the user during authentication.
* **PASSWORD**: Only the **BCrypt hash** of the password is stored. If an
    attacker gets access to the database, the plaintext passwords are not
    revealed directly.
* **ROLE**: The role of the user, e.g. `ADMIN` or `USER`.

The `toString()` method does not include the password hash, so it can't
end up in log files.

### Repository: UserAccountRepository

```Java
interface UserAccountRepository extends JpaRepository<UserAccount, Long>
{
    Optional<UserAccount> findByUsername(String username);
}
```

Spring Data JPA derives the query from the method name `findByUsername()`,
so there is no need to implement this method.

### Service: DatabaseUserDetailsService

```Java
@Service
public class DatabaseUserDetailsService implements UserDetailsService
{
    @Autowired
    private UserAccountRepository repository;

    @Override
    public UserDetails loadUserByUsername(String username)
        throws UsernameNotFoundException
    {
        Optional<UserAccount> optionalUser =
                repository.findByUsername(username);
        if(optionalUser.isPresent())
        {
            UserAccount user = optionalUser.get();
            return User.withUsername(user.getUsername())
                    .password(user.getPassword())
                    .roles(user.getRole())
                    .build();
        }
        else
        {
            throw new UsernameNotFoundException("Unknown user: " + username);
        }
    }
}
```

The `UserDetailsService` interface is a core component in Spring Security
responsible for retrieving user-related data. Because
`DatabaseUserDetailsService` is a Spring bean (`@Service`), Spring Security
uses it automatically for authentication.

When a user attempts to authenticate, Spring Security calls
`loadUserByUsername()` with the username from the `Authorization` header:
* **Known user**: The method reads the `UserAccount` from the database and
    converts it into a `UserDetails` object (username, password hash,
    roles). Spring Security then uses the `PasswordEncoder` bean to compare
    the password from the request with the stored BCrypt hash.
* **Unknown user**: The method throws a `UsernameNotFoundException`, and
    the client gets a **401 Unauthorized** response.

### Initial Data: data.sql

The articles and the users are inserted by the
`src/main/resources/data.sql` script:

```
-- Articles
INSERT INTO article (description, price) VALUES ('Design Patterns', 4295);
INSERT INTO article (description, price) VALUES ('Effective Java', 3336);

-- User credentials: the passwords are stored as BCrypt hashes
INSERT INTO user_account (username, password, role)

VALUES ('burns',
        '$2a$10$VklAal7VhCAQckGzQbM0B.qtXg/JUfLDOahUbpiFeBfkXGnqAIcNK',
        'ADMIN');

INSERT INTO user_account (username, password, role)
VALUES ('homer',
        '$2a$10$1gq03fpAuLWY.tEoXGow..lQaFdNk67yLs7qtHyLZkBpFqnAMPi9i',
        'USER');
```

The ids are not part of the `INSERT` statements: both entities use
`@GeneratedValue(strategy = GenerationType.IDENTITY)`, so the database
assigns the ids, both for these rows and for articles inserted later via
the REST API.

Spring Boot executes `data.sql` at startup. By default, this happens
**before** Hibernate has created the tables, so we have to change the
order in `application.properties`:

```
# Execute data.sql after Hibernate has created the tables
spring.jpa.defer-datasource-initialization=true
```

Note that the source code contains **no plaintext passwords** anymore,
only their BCrypt hashes. The plaintext passwords in the SQL comments are
only there to make the example easy to try out.

## References

* [Spring Security Basic Authentication](https://www.baeldung.com/spring-security-basic-authentication)
* [YouTube: HTTP Basic Authentication using Spring Security](https://youtu.be/hF-iMHpl970)

*Egon Teiniker, 2017-2026, GPL v3.0*
