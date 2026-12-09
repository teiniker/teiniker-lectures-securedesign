# Cross-Site-Scripting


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

## XSS Attacks

Here are some examples of XSS attack strings:

* Execute a **reflected XSS** attack:

```
Username: <script>alert('XSS');</script>
```

* Read **cookie** values:
  First, we create a cookie which can be read by a attacker.

```
URL: https://localhost:8443/set-cookie

Username: <script>alert(document.cookie);</script>
```

**Note**: The `alert()` dialog does not work in a browser started by
**OWASP ZAP** ("Manual Explore"). This browser is controlled by WebDriver
(geckodriver), which closes JavaScript dialogs automatically. Use one of the
following options instead:

* Configure a normal browser to use ZAP as a proxy (e.g. `localhost:8080`)
    and trust ZAP's root CA certificate.
* Use an attack string which does not depend on a dialog:

```
Username: <script>document.body.style.background='red';</script>
```

## XSS Prevention

* **HTML Encoding embedded data**:
  All data embedded in a HTML page must be HTML encoded. 
  
  This is done by the Thymeleaf template engine. 
  We should avoid using `th:utext` (which outputs unescaped HTML) and 
  instead use `th:text`, which automatically escapes any HTML characters. 

  ```html
      <dd th:text="${username}">marge</dd>
  ```

* **HTTPOnly Cookies**:
  Cookies should be marked as **HTTPOnly** to prevent JavaScript from 
  accessing them.
  This can be done by setting the HttpOnly flag in the cookie.
  In addition, the **Secure** flag should be set to prevent the cookie 
  from being sent over an unencrypted connection.

  ```Java
    Cookie cookie = new Cookie("SESSIONID", "A887B32D3520132167568B487BDAF2F4");
    cookie.setHttpOnly(true);
    cookie.setSecure(true);
    response.addCookie(cookie);
  ```

*Egon Teiniker, 2017-2026, GPL v3.0*