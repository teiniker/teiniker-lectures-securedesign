# John the Ripper

John the Ripper (JtR) is an Open Source password security auditing and
password recovery tool available for many operating systems. It takes
**password hashes** (not plaintext passwords) and tries to recover the
original password by hashing candidate passwords and comparing the result
against the stored hash.

It is used to find weak passwords, so that they can be replaced before an
attacker exploits them. The "jumbo" build adds support for hundreds of hash
and file formats as well as helper tools such as `zip2john` and `unshadow`.

John tries candidate passwords in several **cracking modes**:

* **Single crack mode**: derives candidates from information in the hash
    file itself (login name, full name), applying mangling rules. This is
    the fastest mode and a good first attempt.

* **Wordlist mode**: hashes every word of a given wordlist and compares it
    to the target. Optional **rules** mangle each word (e.g. append digits,
    change case) to cover common variations.

* **Incremental mode**: a brute-force mode that tries all character
    combinations in a configurable order. It is the most powerful but also
    the slowest mode, and in principle never terminates.

* **Mask mode**: brute-forces a known password pattern, for example four
    letters followed by two digits (`?l?l?l?l?d?d`).

When John is called without a mode, it runs single crack mode first, then
wordlist mode with a default wordlist, and finally incremental mode.


## Setup

We can build John the Ripper from source:

```bash
$ git clone https://github.com/openwall/john.git
$ cd john/src
$ ./configure && make
```

In `.bashrc` add the following lines:

```bash
export JOHN_HOME=/home/student/github/john
alias john="$JOHN_HOME/run/john"
alias zip2john="$JOHN_HOME/run/zip2john"
```

## Using John the Ripper

A John run has the general form:

```bash
$ john [OPTIONS] PASSWORD-FILE
```

The `PASSWORD-FILE` contains one hash per line. Use `john --help` to list
all options. The most important ones are:

* `--format=NAME`: select the hash type (e.g. `Raw-SHA256`, `crypt`).
    John guesses the format otherwise, which can be wrong. List all
    supported formats with `john --list=formats`.

* `--single`: run single crack mode only.

* `--wordlist=FILE`: run wordlist mode with the given wordlist.

* `--rules[=SECTION]`: apply word mangling rules in wordlist mode.

* `--incremental[=MODE]`: run brute-force (incremental) mode.

* `--mask=MASK`: brute-force a known pattern, e.g.
    `--mask=?l?l?l?l?d?d`.

* `--show PASSWORD-FILE`: display the already cracked passwords for that
    file in readable `user:password` form.

* `--pot=FILE`: use a custom pot file instead of the default
    `$JOHN_HOME/run/john.pot`.

* `--session=NAME` and `--restore[=NAME]`: save a long-running session and
    resume it later.

* `--status[=NAME]`: show the progress of a running or saved session.

While John is running, pressing any key prints the current status, and
`Ctrl-C` aborts the run (the session is saved so it can be restored).

### The Pot File

Every password John cracks is written to its **pot file**
(`$JOHN_HOME/run/john.pot`), one `hash:password` pair per line. A hash that
is already in the pot file is not cracked again. To start from scratch,
remove the pot file:

```bash
$ rm $JOHN_HOME/run/john.pot
```

### Preparing Hashes

John does not read `/etc/shadow` or binary files directly. Helper tools
extract a hash that John understands:

* `unshadow /etc/passwd /etc/shadow > hashes.txt` combines the password
    and shadow files for cracking Linux login passwords.

* `zip2john archive.zip > hash.txt` extracts the hash from a ZIP file.
    Similar tools exist for other formats (`rar2john`, `ssh2john`, ...).

## References

* [John the Ripper](https://github.com/openwall/john)

* [John the Ripper - Modes](https://www.openwall.com/john/doc/MODES.shtml)

* [John the Ripper - Options](https://www.openwall.com/john/doc/OPTIONS.shtml)

*Egon Teiniker, 2025-2026, GPL v3.0*
