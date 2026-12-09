# Web Application Access Control 

## Build and Run

We build and run the application like any Spring-Boot application:
```bash
$ mvn spring-boot:run 
```

## Accessing the Web Application

The running web application can be accessed by a browser or a command line tool:
```
URL: https://localhost:8443/index.html
```

Access to these web pages is permission-based:
* **index.html**: no login needed
* **Info page**: login as USER (homer/homer)
* **Configuration page**: login as ADMIN (burns/burns)

To **change the user**, we have to **logout** first.


## Implementation

This web application consists only of static HTML pages. These pages are arranged according to 
roles (`user` and `admin`).
```bash
$ tree src/main/resources/
src/main/resources/
├── application.properties
├── server.jks
├── static
│       ├── admin
│       │    └── configuration.html
│       ├── css
│       │    └── style.css
│       ├── index.html
│       └── user
│            └── info.html
└── templates
    ├── error.html
    └── login.html
```

We can only access the static HTML files if we log in as a user with 
the right role.

Note that with a login a new `JSESSIONID` cookie will be created and with 
a logout, this cookie will be invalidated.


## Spring Security Configurations

The security configuration is split into two parts:
* `application.properties`: TLS settings of the embedded Tomcat server.
* `SecurityConfig`: users, authentication, authorization, and logout,
    defined as Spring beans.

### Transport Layer Security (TLS)

All pages, including the login form, are only served over HTTPS. Otherwise,
usernames, passwords, and session cookies would be transmitted in plain
text. The server certificate and its private key are stored in the
`server.jks` keystore (PKCS12 format):

```properties
server.ssl.key-store=classpath:server.jks
server.ssl.key-store-type=pkcs12
server.ssl.key-store-password=student
server.ssl.key-password=student
server.ssl.key-alias=server
server.port=8443
```

Note that the keystore passwords are stored in plain text, which is only
acceptable for a demo. In production, such secrets should be passed in
via environment variables or a secrets manager.

### Users and Password Storage

We define users with usernames and passwords and assign roles to them.
The `InMemoryUserDetailsManager` keeps these users in memory, which is
fine for a demo, but real applications load them from a database.

```Java
    @Bean
    public BCryptPasswordEncoder passwordEncoder()
    {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder)
    {
        UserDetails admin = User.withUsername("burns")
                .password(encoder.encode("burns"))
                .roles("ADMIN")
                .build();

        UserDetails user = User.withUsername("homer")
                .password(encoder.encode("homer"))
                .roles("USER")
                .build();

        return new InMemoryUserDetailsManager(admin, user);
    }
```

Passwords are never stored in plain text. The `BCryptPasswordEncoder`
creates a **salted, slow hash** for each password. During login, Spring
Security hashes the entered password and compares it with the stored hash.

### Security Filter Chain

The `SecurityFilterChain` bean configures how every HTTP request is
processed before it reaches a static resource or a controller:

```Java
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity httpSecurity) throws Exception
    {
        httpSecurity
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/index.html", "/css/**").permitAll()
                        .requestMatchers("/user/**").hasRole("USER")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .formLogin((form) ->form
                        .loginPage("/login")
                        .defaultSuccessUrl("/index.html")
                        .permitAll()
                )
                .logout((logout) -> logout
                        .logoutSuccessUrl("/index.html")
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                );

        return httpSecurity.build();
    }
```

#### Authorization

The `requestMatchers` define which resources each role may access:

| URL pattern               | Access rule                         |
|---------------------------|-------------------------------------|
| `/index.html`, `/css/**`  | everyone, no login needed           |
| `/user/**`                | users with role `USER`              |
| `/admin/**`               | users with role `ADMIN`             |
| any other URL             | any authenticated user              |

* The rules are checked **from top to bottom** and the **first matching
    rule wins**. Therefore, specific rules must come before general ones.
* `hasRole("USER")` checks for the authority `ROLE_USER`, which was
    created by `.roles("USER")`.
* `anyRequest().authenticated()` implements **deny by default**: a new
    page is protected, even if we forget to add a rule for it.
* The stylesheet under `/css/**` is public, so that the public pages and
    the login page can be rendered before login.

If an authenticated user requests a page without having the required role,
Spring Security responds with `403 Forbidden`. Spring Boot then renders the
`templates/error.html` page ("Access Denied").

#### Authentication

`formLogin()` enables **form-based login**. If an anonymous user requests a
protected page, Spring Security redirects the browser to the login page.
With `loginPage("/login")`, we replace the generated default page with our
own `login.html` template, which is returned by the `LoginController`:

```Java
@Controller
public class LoginController
{
    @GetMapping("/login")
    public String login()
    {
        return "login";
    }
}
```

The controller only handles `GET /login`. The form submission
`POST /login` with the `username` and `password` parameters is processed
by Spring Security itself:
* **Successful login**: a new session is created (new `JSESSIONID`,
    protection against session fixation) and the browser is redirected
    to `/index.html` (`defaultSuccessUrl`).
* **Failed login**: the browser is redirected to `/login?error` and the
    login page displays an error message.

```mermaid
%%{init: {"sequence": {"mirrorActors": false}}}%%
sequenceDiagram
    participant browser as :̲B̲r̲o̲w̲s̲e̲r̲
    participant chain as :̲S̲e̲c̲u̲r̲i̲t̲y̲F̲i̲l̲t̲e̲r̲C̲h̲a̲i̲n̲
    participant login as :̲L̲o̲g̲i̲n̲C̲o̲n̲t̲r̲o̲l̲l̲e̲r̲
    participant resource as :̲R̲e̲s̲o̲u̲r̲c̲e̲H̲a̲n̲d̲l̲e̲r̲

    browser ->> chain: GET /user/info.html
    chain -->> browser: 302 Location: /login
    browser ->> chain: GET /login
    chain ->> login: login()
    login -->> browser: 200 login.html
    browser ->> chain: POST /login (username, password)
    chain ->> chain: authenticate (BCrypt hash)
    chain -->> browser: 302 Location: /index.html, new JSESSIONID
    browser ->> chain: GET /user/info.html (JSESSIONID)
    chain ->> chain: hasRole("USER")
    chain ->> resource: forward request
    resource -->> browser: 200 info.html
```

#### Logout

A `POST /logout` request ends the user's session:
* The session is invalidated on the server.
* The `JSESSIONID` cookie is deleted in the browser (`deleteCookies`).
* The browser is redirected to `/index.html` (`logoutSuccessUrl`).

To change the user, we have to log out first.

#### Cross-Site Request Forgery (CSRF)

Note that we have **disabled the CSRF tokens** for now, so that we can
easily send requests with `curl`. If CSRF protection is enabled,
Thymeleaf's `th:action` automatically adds the hidden `_csrf` token to
the login form, but the logout form in the static `index.html` would also
need a token.

## Resources

*Egon Teiniker, 2017-2026, GPL v3.0*