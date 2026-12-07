# John the Ripper

John the Ripper is an Open Source password security auditing and password recovery tool 
available for many operating systems. 

## Cracking Raw Hash Values

We store the hash values in a text file and call `john` with the right 
hash algorithm (`--format=Raw-SHA256`): 

```bash
$ cat sha256.txt 
2aaab795b3836904f82efc6ca2285d927aed75206214e1da383418eb90c9052f
b4b811fa40505329ae871e52f03527c3720c9af7fb8607819658535c5484c41e

$ john --format=Raw-SHA256 sha256.txt
```

The cracked passwords are stored in **John's pot file**, one `hash:password`
pair per line:

```bash
$ cat /home/student/github/john/run/john.pot
$SHA256$2aaab795b3836904f82efc6ca2285d927aed75206214e1da383418eb90c9052f:secret
```

We can list the already cracked passwords together with their original
hashes:
```bash
$ john --format=Raw-SHA256 --show sha256.txt
```

To start from scratch, we remove this file:
```bash
$ rm /home/student/github/john/run/john.pot
```


## Cracking Linux Passwords

The `passwords-shadow.txt` file has the format of `/etc/shadow`. The hashes
shown here start with `$y$`, which is the **yescrypt** scheme used by default
on current Linux distributions. John detects the scheme automatically:

```bash
$ cat passwords-shadow.txt
root:$y$j9T$nbRYTz3bDdOiPlNuHuMMt.$oP6I61fu4IkqeDSMJiurixqWegeu5npt9jpESxExR./:20718:0:99999:7:::
student:$y$j9T$XHHrQrvx4erxmFyfp/SOc1$6jmGm4rX1Qn6m2f2O3Haz/CaD3xPeEe6livvOIg.sJ9:20718:0:99999:7:::

$ john passwords-shadow.txt
```


## References
* [Youtube: Password Cracking With John The Ripper](https://youtu.be/XjVYl1Ts6XI)

* [John the Ripper Password Cracker](https://www.openwall.com/john/) 
	
* [10k Most Common Passwords](https://github.com/danielmiessler/SecLists/blob/master/Passwords/Common-Credentials/10k-most-common.txt)	

* [crunch - Wordlist Generator](https://sourceforge.net/p/crunch-wordlist/code/ci/master/tree/)

  
*Egon Teiniker, 2025-2026, GPL v3.0*	