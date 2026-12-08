# Script-Based Validation

Many web applications validate user input with **JavaScript** in the
browser. This gives the user immediate feedback, but it does not protect
the server: the script runs on the client and can be bypassed.

In this example, a user sets a new password. The password must be
entered twice, and a JavaScript checks that both inputs are equal before
the form is submitted.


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


## The Set Password Form

The form contains two password fields (`index.html`):

```HTML
<script src="js/validate.js" defer></script>
...
<form id="password-form" action="password" method="POST">
    <input type="password" id="password" name="password" minlength="10" required>
    <input type="password" id="confirm" required>
    <button class="btn btn-primary" type="submit">Set Password</button>
</form>
```

Note that only the first field has a `name` attribute. Fields without a
name are **not sent to the server**, so the request contains only one
password:

```
POST /password HTTP/1.1
Content-Type: application/x-www-form-urlencoded

password=love4duffbeer
```

The JavaScript is stored in a separate file (`js/validate.js`) instead of
an inline `<script>` block. This allows a strict Content Security Policy
(e.g. `script-src 'self'`) later.


## The JavaScript Validation

`js/validate.js` compares both inputs:

```JavaScript
function passwordsMatch()
{
    if (confirm.value !== password.value)
    {
        confirm.setCustomValidity("The passwords do not match.");
        hint.textContent = "The passwords do not match.";
        hint.classList.add("error");
        return false;
    }
    confirm.setCustomValidity("");
    hint.textContent = "Enter the same password again.";
    hint.classList.remove("error");
    return true;
}

// Immediate feedback while typing
password.addEventListener("input", passwordsMatch);
confirm.addEventListener("input", passwordsMatch);

// Validate again before the form is submitted
form.addEventListener("submit", (event) =>
{
    if (!passwordsMatch())
    {
        event.preventDefault();     // do not send the request
        confirm.reportValidity();   // show the message
    }
});
```

* `setCustomValidity()` marks the confirm field as invalid. The browser
    then blocks the submission, like for HTML constraints such as
    `required` or `minlength`.

* The `submit` handler checks the passwords again and calls
    `event.preventDefault()` if they differ, so no request is sent.

* Only if both passwords are equal, the browser sends the request to the
    server. The next page (`display.html`) shows the new password.


## The Server Side

The controller receives a single password:

```Java
@PostMapping("/password")
public String setPassword(@RequestParam(name="password") String password,
                          Model model)
{
    model.addAttribute("password", password);
    return "display";
}
```

The server **cannot check** whether both passwords were equal, because
the second one is never transmitted. It also does not check the minimum
length. It completely relies on the validation in the browser.


## Bypass the JavaScript Validation

To bypass the client-side validation, we can:

A) **Disable JavaScript** in the browser. The equality check is not
executed, but the HTML constraints (`required`, `minlength`) still are.

B) Use the **browser's web development tools**:

* Remove the `<script>` element or the event listeners.

* Submit the form directly from the console. `form.submit()` neither
    fires the `submit` event nor checks the HTML constraints:

    ```JavaScript
    document.getElementById("password-form").submit();
    ```

    The password is sent even if it is empty or shorter than 10
    characters.

    For comparison, `form.requestSubmit()` behaves like a click on the
    submit button. It checks the HTML constraints and fires the `submit`
    event, so the JavaScript validation blocks the request:

    ```JavaScript
    document.getElementById("password-form").requestSubmit();
    ```

    | Method            | Constraints | `submit` event | Request sent  |
    |-------------------|-------------|----------------|---------------|
    | Button click      | checked     | fired          | only if valid |
    | `requestSubmit()` | checked     | fired          | only if valid |
    | `submit()`        | skipped     | not fired      | always        |

C) Use an **interception proxy** to modify and send again the HTTP
request:

```
POST https://localhost:8443/password HTTP/1.1
host: localhost:8443
Content-Type: application/x-www-form-urlencoded

password=x
```

D) Use another client:

```bash
$ curl -ki -X POST -d 'password=x' https://localhost:8443/password
```

In all cases, the server accepts the password `x`, although it is too
short and was never confirmed.

**Conclusion**: Client-side validation improves the **usability**, but
it is **no security control**. Every validation must be repeated on the
server side.


## References

* Dafydd Stuttard, Marcus Pinto. **The Web Application Hacker's
    Handbook**. Wiley, 2nd Edition, 2011
    * Chapter 5: Bypassing Client-Side Controls

*Egon Teiniker, 2017-2026, GPL v3.0*
