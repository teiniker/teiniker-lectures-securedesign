# Path Traversal Attack

A **Path Traversal** attack (also known as **Directory Traversal** or
**File Path Injection**) aims to access files and directories that are
stored **outside the intended folder**, e.g. outside the web root folder.

By manipulating variables that reference files with **dot-dot-slash
(`../`)** sequences and its variations, it may be possible to access
arbitrary files and directories stored on the file system, including
application source code, configuration, and critical system files, limited
only by the operating system's access control. The attacker uses `../`
sequences to move up to the root directory, thus permitting navigation
through the file system.

## Example

The `FileManager` reads files from the base directory `./doc`. The file
name is passed in by the user:

```Java
    File file = new File(BASE_DIRECTORY, name);
```

For a regular file name, the expected file is read:
```
name = "TODO.txt"   =>   ./doc/TODO.txt
```

But an attacker can pass a file name which leaves the base directory:
```
name = "../src/main/java/org/se/lab/FileManager.java"
     =>   ./doc/../src/main/java/org/se/lab/FileManager.java
     =>   ./src/main/java/org/se/lab/FileManager.java
```

## Implications

The consequences depend on the permissions of the process which runs the
application. If a web application is running as the root user, there is
almost no limit to what an attacker can access.

* **Reading files**: Source code, configuration files with database
    credentials or API keys (e.g. `application.properties`), private keys
    (e.g. `server.jks`), or system files like `/etc/passwd` and
    `/etc/shadow`.

* **Writing files**: If the file name is used for writing (e.g. in a file
    upload), an attacker can **overwrite** existing files or place new
    ones, e.g. a script in the web root folder or an SSH key in
    `~/.ssh/authorized_keys`. This can lead to **remote code execution**.

* **Deleting files**: If the file name is used for deleting, an attacker
    can delete arbitrary files (**denial of service**).

## Variations

Simple filters, e.g. removing all `../` sequences, are easy to bypass.
Attackers use many variations of the same path:

| Variation               | Example                        |
|-------------------------|--------------------------------|
| Absolute path           | `/etc/passwd`                  |
| Windows separator       | `..\..\boot.ini`               |
| URL encoding            | `%2e%2e%2f`                    |
| Double URL encoding     | `%252e%252e%252f`              |
| Nested sequences        | `....//` (`../` after removal) |
| Unicode (full width)    | `．．／` (`../` after NFKC)    |
| Null byte (old systems) | `../../etc/passwd%00.png`      |

Therefore, the key to defending against path traversal is to first
**canonicalize** (normalize) and then **validate** any given file path.

## Defenses

### Regular Expressions (Allow List)

The simplest defense is to accept only **file names** (not paths) which
match an **allow list** pattern. In our example, `FileManager` uses the
following regular expression:

```Java
    private static final String FILENAME_REGEX = "^[a-zA-Z0-9 ]{1,25}\\.?[a-zA-Z0-9]{0,3}$";
    private final Pattern FILENAME_PATTERN = Pattern.compile(FILENAME_REGEX);

    public String readFile(final String name)
    {
        if (name == null)
            throw new IllegalArgumentException();
        if (!FILENAME_PATTERN.matcher(Normalizer.normalize(name, Form.NFKC)).matches())
            throw new IllegalArgumentException("Invalid file name: " + name);

        File file = new File(BASE_DIRECTORY, name);
        // ...
    }
```

A valid file name consists of 1 to 25 letters, digits, or spaces, followed
by an optional dot and an extension of up to 3 letters or digits.
Characters like `.`, `/`, and `\` cannot be combined into a path, so
neither `../` nor an absolute path can pass.

The input is **normalized** (`Normalizer.normalize(name, Form.NFKC)`)
**before** it is validated. Unicode contains different characters which
look alike, e.g. the full width characters `．．／`, which become `../` after
NFKC normalization. Validating the normalized form ensures that the check
and a later processing step see the same string.

| Input              | Result   |
|--------------------|----------|
| `TODO.txt`         | accepted |
| `README`           | accepted |
| `../etc/passwd`    | rejected |
| `/etc/passwd`      | rejected |
| `C:\boot.ini`      | rejected |
| `．．／x`          | rejected |
| `my-file.txt`      | rejected |
| `report.final.txt` | rejected |
| `notes.html`       | rejected |

As the last three rows show, an allow list is **restrictive**: valid names
with a hyphen, a second dot, or a longer extension are also rejected. This
is fine if we control the file names, but often too strict for files
named by users. Also, this approach does not support subdirectories.

### Canonical Path

A more flexible defense is to **canonicalize the path name before
validating it** and to check that the resulting path is still inside the
base directory.

The `getCanonicalPath()` method resolves all aliases, shortcuts, and
symbolic links consistently across all platforms. Special file names such
as dot dot (`..`) are also removed, so that the input is reduced to a
canonicalized form before validation is carried out.

```Java
    File f = new File(BASE_DIRECTORY, "../../se/lab/FileManager.java");
    System.out.println("Relative Path : " + f.getPath());
    System.out.println("Absolute Path : " + f.getAbsolutePath());
    System.out.println("CanonicalPath : " + f.getCanonicalPath());

    File baseDir = new File(BASE_DIRECTORY);
    String basePath = baseDir.getCanonicalPath();
    System.out.println("Base Directory: " + basePath);
    Assert.assertFalse(f.getCanonicalPath().startsWith(basePath));
```

The output of `CanonicalPathTest` shows the different forms of the path
(shortened to `.../filesystem`):

```
Relative Path : ./doc/../../se/lab/FileManager.java
Absolute Path : .../filesystem/PathTraversal-Attack/./doc/../../se/lab/FileManager.java
CanonicalPath : .../filesystem/se/lab/FileManager.java
Base Directory: .../filesystem/PathTraversal-Attack/doc
```

Only the canonical path shows where the file really is: outside the base
directory. Therefore, the check fails and the file must not be accessed.

**Note**: Comparing paths as **strings** with `startsWith()` has a pitfall.
The path `/app/doc-secret/key.txt` starts with the string `/app/doc`, even
though it is not inside the base directory `/app/doc`. To avoid this, we
can compare `Path` objects, which compare complete path elements:

```Java
    Path base = Path.of(BASE_DIRECTORY).toRealPath();
    Path file = base.resolve(name).normalize();
    if (!file.startsWith(base))
        throw new IllegalArgumentException("Invalid file name: " + name);
```

* `toRealPath()` returns the canonical path of the base directory
    (including resolved symbolic links).
* `normalize()` removes `.` and `..` elements from the requested path.
* `Path.startsWith()` compares path elements, so
    `/app/doc-secret/key.txt` is **not** inside `/app/doc`. Absolute paths
    like `/etc/passwd` are rejected as well, because `resolve()` returns
    them unchanged.

Note that `normalize()` does not resolve symbolic links. If an attacker
can create symbolic links inside the base directory, we should also call
`toRealPath()` on the file before the check.

### Further Defenses

* **Indirection**: Don't use file names from the user at all. Instead, map
    an ID to a file name on the server, e.g. `?file=3` instead of
    `?file=report.pdf`.

* **Least privilege**: Run the application with a user that can only
    access the files it needs. Containers or a `chroot` environment further
    limit the accessible part of the file system.

## References

* [OWASP: Path Traversal](https://owasp.org/www-community/attacks/Path_Traversal)

* [SEI CERT: FIO16-J. Canonicalize path names before validating them](https://wiki.sei.cmu.edu/confluence/display/java/FIO16-J.+Canonicalize+path+names+before+validating+them)

*Egon Teiniker, 2017-2026, GPL v3.0*
