# SQLMap

**sqlmap** is an open-source penetration testing tool used to 
**detect and exploit SQL injection flaws in web applications**. 

By automating the process of identifying vulnerable parameters and 
crafting malicious payloads, it saves security testers a great deal 
of time compared to manual testing. Sqlmap supports various database 
management systems, injection techniques (error-based, union-based, 
time-based, boolean-based, etc.), and can even provide database 
takeover capabilities once a successful injection is discovered.

## Setup 

```bash
$ sudo apt install sqlmap

$ sqlmap --version
```

We can also download the latest version of sqlmap from the 
[sqlmap website](https://sqlmap.org/).


## Parameter Usage

The following examples attack the `SpringBoot-MVC-Search` application
(see `../SpringBoot-MVC-Search`). A complete list of all flags is shown by:

```bash
$ sqlmap -hh
```

### Target and Request

* **-u URL**: The **target URL**. For a GET request, the parameters are part
    of the URL, e.g. `-u "http://www.site.com/vuln.php?id=1"`.

* **--data=DATA**: The **POST data** to send. sqlmap tests each parameter in
    this string.

    ```bash
    $ sqlmap -u "https://localhost:8443/" --data="username=homer"
    ```

* **-r FILE**: Loads a **complete HTTP request** from a file, e.g. a request
    saved from ZAP or Burp. This is the easiest way to include all headers,
    cookies, and parameters:

    ```bash
    $ sqlmap -r request.txt
    ```

* **-p PARAM**: Tests only the given **parameter(s)**, e.g. `-p username`.

* **--cookie=COOKIE**: Sends a **cookie**, e.g. a session cookie to attack
    pages that require a login: `--cookie="JSESSIONID=8F2A..."`.

* **--proxy=PROXY**: Sends all requests through a **proxy**, e.g. ZAP, so
    that we can watch the payloads: `--proxy="http://localhost:8080"`.

* **--forms**: Parses the HTML **forms** on the target page and tests them.

### Detection

* **--level=1-5**: The **number of tests** (default 1). Higher levels test
    more payloads and more injection points (e.g. cookies at level 2, the
    `User-Agent` and `Referer` headers at level 3).

* **--risk=1-3**: The **risk of the payloads** (default 1). Higher risks use
    heavy time-based queries and `OR`-based payloads, which can **modify
    data** (e.g. in an `UPDATE` statement). Use them only on test systems.

* **--dbms=DBMS**: Skips the fingerprinting and uses the given database,
    e.g. `--dbms=SQLite`. This is useful if sqlmap misidentifies the
    database, e.g. when the application hides error messages.

* **--string=STRING**: A text which is only shown when the injected
    condition is **true**, e.g. `--string="homer.simpson"`. This helps
    sqlmap to distinguish true and false responses (boolean-based blind).

* **--technique=TECH**: The technique option in sqlmap specifies the
    **SQL injection techniques** that sqlmap should focus on during its
    testing (default `BEUSTQ`):

    * **B: Boolean-based blind SQL injection**

    This technique relies on sending crafted SQL queries that return different
    results (true or false) depending on whether a specific condition is met. It
    does not require visible error messages or data output but relies on
    observing changes in the application's behavior (e.g., different content in
    the response, page rendering, or HTTP status codes).

    * **E: Error-based SQL injection**

    The data is extracted from **database error messages** which are shown
    in the response.

    * **U: UNION query-based SQL injection**

    A `UNION SELECT` appends the attacker's query to the original one, and
    the data is shown directly in the page. This is the **fastest**
    technique.

    * **S: Stacked queries**

    A **second SQL statement** is appended with a `;`, e.g.
    `'; DROP TABLE users --`. This only works if the database driver
    executes multiple statements.

    * **T: Time-based blind SQL injection**

    This technique sends SQL queries that include time delays (e.g., SLEEP(5) in
    MySQL or pg_sleep(5) in PostgreSQL) to infer true/false conditions based on
    the time it takes for the server to respond. If the response delay matches
    the query, it indicates a successful injection point.

    * **Q: Inline queries**

    A **subquery** is injected into the original query, e.g.
    `(SELECT ...)`.

    By using `--technique=BT`, sqlmap will only attempt boolean-based blind and
    time-based blind SQL injection methods, ignoring other techniques such as
    error-based or union-based. This is particularly useful when the application
    doesn't display error messages or return visible data directly, which is
    often the case in hardened or production environments.

### Enumeration

* **--banner**, **--current-user**, **--current-db**: Retrieves the
    **database version**, the **database user**, and the **current
    database**.

* **--dbs**: Lists all **databases**.

* **--tables**: Lists the **tables** (of the database given by `-D`).

* **--columns**: Lists the **columns** (of the table given by `-T`).

* **--dump**: Reads the **content** of a table. Together with `-D`, `-T`,
    and `-C`, we can select the database, table, and columns:

    ```bash
    $ sqlmap -u "https://localhost:8443/" --data="username=homer" --batch \
        --dump -T users -C username,password
    ```

* **--where=CONDITION**: Reads only the matching rows, e.g.
    `--where="id < 5"`.

* **--sql-shell**: Opens an **interactive SQL shell** on the target database.

### General Options

* **--batch**: sqlmap runs **without asking questions**. Every prompt is
    answered automatically with the **default answer**, e.g.
    `[Y/n] Y`. This makes runs repeatable and is needed in scripts.
    Note that the defaults include a **dictionary attack** on found password
    hashes.

* **--answers=ANSWERS**: Overrides the answers to specific questions, e.g.
    `--answers="crack=N"` to skip the dictionary attack.

* **--flush-session**: sqlmap caches its results in a **session file** per
    host (`~/.local/share/sqlmap/output/<host>/session.sqlite`). If the
    database content has changed, sqlmap shows the old results. This flag
    clears the cache for the current target.

* **--fresh-queries**: Keeps the detected injection points, but runs the
    queries again (e.g. `--dump`) instead of reading them from the session.

* **--threads=N**: Number of **concurrent requests** (default 1, max. 10).
    Speeds up blind injection.

* **-v 0-6**: **Verbosity** level (default 1). With `-v 3`, sqlmap shows
    each payload it sends.

* **--output-dir=DIR**: Stores the session and the results in the given
    directory instead of `~/.local/share/sqlmap/output`.


## References

* [YouTube: How Hackers Exploit SQL Injections And Use SQLmap](https://youtu.be/WsufKF2N6Sg?si=lqXvvIHhq1PSJeRv)

* [SQLMap](https://sqlmap.org/)

* [SQLMap Wiki](https://github.com/sqlmapproject/sqlmap/wiki)


*Egon Teiniker, 2020-2026, GPL v3.0*
 