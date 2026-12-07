# Example: SpringBoot Authorization with a User Database

## Setup Spring Security Authorization

We use the **Spring Security** module to realize Basic Authentication.
Thus, we include a dependency to `pom.xml`:

```
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-security</artifactId>
    </dependency>
```

Now we can add a `SecurityConfig` class. All security related settings can be found there
(compare this with the `spring-security.xml` we used in our web applications):

```Java
@Configuration
@EnableWebSecurity
public class SecurityConfig
{
    @Bean
    public BCryptPasswordEncoder passwordEncoder()
    {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity httpSecurity)
        throws Exception
    {
        httpSecurity
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/infos").permitAll()
                        .requestMatchers("/articles/**").hasRole("USER")
                        .anyRequest().authenticated()
                )
                .httpBasic(withDefaults());
        return httpSecurity.build();
    }
}
```

The `authorizeHttpRequests()` rules define **who can access which
resource**. The rules are checked in the given order:
* `/infos`: can be accessed by everyone, without authentication
    (`permitAll()`).
* `/articles/**`: can only be accessed by authenticated users in the role
    `USER` (`hasRole("USER")`).
* Any other request: requires an authenticated user.

## Read User Credentials from a Database

The `SecurityConfig` class does not contain any users. Instead, the user
credentials and roles are stored in the database table `user_account`.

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

* **UserAccount**: A JPA entity which is mapped to the table
    `user_account`. Besides the username, it stores the **BCrypt hash** of
    the password (never the plaintext password) and the **role** of the
    user.
* **UserAccountRepository**: Spring Data JPA derives the query from the
    method name `findByUsername()`.
* **DatabaseUserDetailsService**: Implements the `UserDetailsService`
    interface. Because it is a Spring bean (`@Service`), Spring Security
    uses it automatically. When a user attempts to authenticate, Spring
    Security calls `loadUserByUsername()`, which reads the `UserAccount`
    from the database and converts it into a `UserDetails` object
    (username, password hash, roles). If the user does not exist, a
    `UsernameNotFoundException` is thrown.

The **role** stored in the database is used for authorization:
`roles("USER")` adds the authority `ROLE_USER` to the `UserDetails`
object, which is checked by `hasRole("USER")` in the `SecurityConfig`.

The articles and the users are inserted by the
`src/main/resources/data.sql` script at startup (user part):

```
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

Because Spring Boot executes `data.sql` before Hibernate has created the
tables by default, the order is changed in `application.properties`:

```
# Execute data.sql after Hibernate has created the tables
spring.jpa.defer-datasource-initialization=true
```

## Access the REST Service

Let's run the example:
```
$ mvn spring-boot:run
```

We can access the public `infos` resource **without authentication**.
```
$ curl -i -k https://localhost:8443/infos

HTTP/1.1 200 
Content-Type: text/plain;charset=UTF-8
Content-Length: 36
Date: Sat, 16 Oct 2021 08:21:56 GMT

Public API Information (Version 1.0)
```

If we try the same with the `articles` resource, we get an **401 Unauthorized** error.
```
$ curl -i -k https://localhost:8443/articles
```

Thus, **only an authenticated user** in the role `USER` has access to the `articles` resource.
```
$ curl -i -k -u homer:homer https://localhost:8443/articles

HTTP/1.1 200 
Content-Type: application/json
Date: Sat, 16 Oct 2021 08:26:54 GMT

[{"id":1,"description":"Design Patterns","price":4295},{"id":2,"description":"Effective Java","price":3336}]
```

A user like `burns` is not allowed to access the `articles` service
because he is not in the role `USER`:

```Bash
$ curl -i -k -u burns:burns https://localhost:8443/articles

HTTP/1.1 403 
Content-Type: application/json
Date: Sun, 09 Feb 2025 20:20:02 GMT

{"timestamp":"2025-02-09T20:20:02.954+00:00","status":403,"error":"Forbidden","path":"/articles"}
```

## References

[YouTube: Secure REST Controllers](https://youtu.be/OYr9HUPmhSw)

*Egon Teiniker, 2017-2026, GPL v3.0*