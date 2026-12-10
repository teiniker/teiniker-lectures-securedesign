# MariaDB Command Line

The **MariaDB command-line client** `mariadb` is an interactive shell
allowing us to manage, explore, and manipulate MariaDB databases directly
from the terminal.

In contrast to SQLite, which opens a database **file**, the `mariadb`
client connects to a **database server**. Therefore, we have to
**authenticate** with a username and a password, and we can only access
the databases for which we have been granted **privileges**.

In the MariaDB client, there are two types of commands:

* **Client commands**: Manage the client itself (e.g. `status`, `source`,
    `exit`). They don't need a `;` and have a short form starting with a
    backslash (e.g. `\s`).
* **SQL statements**: Standard SQL queries, which are sent to the server
    (end with semicolons `;`).

## Connecting to the Server

We start the MariaDB server (if it is not running):

```bash
$ sudo systemctl start mariadb
```

Then we connect with the client:

```bash
$ mariadb -u student -p testdb
Enter password:

MariaDB [testdb]>
```

| Option         | Description                                     |
|----------------|-------------------------------------------------|
| `-u USER`      | Username                                        |
| `-p`           | Asks for the password                           |
| `-h HOST`      | Host of the server (default `localhost`)        |
| `-P PORT`      | Port of the server (default `3306`)             |
| `DATABASE`     | Database to use after login (e.g. `testdb`)     |
| `-e "SQL"`     | Executes the given statement(s) and exits       |
| `-t`           | Table output (default in interactive mode)      |
| `-B`           | Batch mode: tab-separated output                |
| `-N`           | Don't write column names                        |
| `-H` / `-X`    | HTML / XML output                               |

The prompt `MariaDB [testdb]>` shows the current database.

A wrong password is rejected by the server:
```
ERROR 1045 (28000): Access denied for user 'student'@'localhost' (using password: YES)
```

**Note**: We can also pass the password directly (`-pstudent`, without a
space), but then it is visible in the **shell history** and in the
**process list** (`ps`) of other users. It is better to let the client
ask for the password, or to store it in the option file `~/.my.cnf`,
which only we can read (`chmod 600 ~/.my.cnf`):

```
[client]
user=student
password=student
```

### Client Commands

| Command              | Short | Description                                   |
|----------------------|-------|-----------------------------------------------|
| `help`               | `\h`  | Lists available client commands               |
| `status`             | `\s`  | Shows connection, user, server version, TLS   |
| `use DATABASE`       | `\u`  | Changes the current database                  |
| `source FILE`        | `\.`  | Executes SQL statements from a file           |
| `tee FILE`           | `\T`  | Writes all output also to a file              |
| `notee`              | `\t`  | Stops writing to the file                     |
| `clear`              | `\c`  | Clears the current (unfinished) statement     |
| `exit` or `quit`     | `\q`  | Exits the MariaDB client                      |

Instead of `;`, we can terminate a statement with `\G` to display each
row **vertically**, which is useful for wide tables.

### Exploring the Database

The SQLite meta-commands `.tables` and `.schema` correspond to SQL
statements in MariaDB:

| SQLite              | MariaDB                         |
|---------------------|---------------------------------|
| `.databases`        | `SHOW DATABASES;`               |
| `.tables`           | `SHOW TABLES;`                  |
| `.schema tablename` | `SHOW CREATE TABLE tablename;`  |
| `.mode column`      | (default in interactive mode)   |
| `.read filename`    | `source filename`               |
| `.output filename`  | `tee filename`                  |

```bash
MariaDB [testdb]> SHOW DATABASES;
+--------------------+
| Database           |
+--------------------+
| information_schema |
| testdb             |
+--------------------+

MariaDB [testdb]> SHOW TABLES;
+------------------+
| Tables_in_testdb |
+------------------+
| books            |
| characters       |
| users            |
+------------------+

MariaDB [testdb]> DESCRIBE characters;
+------------+--------------+------+-----+---------+-------+
| Field      | Type         | Null | Key | Default | Extra |
+------------+--------------+------+-----+---------+-------+
| id         | int(11)      | NO   | PRI | NULL    |       |
| firstname  | varchar(32)  | NO   |     | NULL    |       |
| lastname   | varchar(32)  | YES  |     | NULL    |       |
| address    | varchar(64)  | YES  |     | NULL    |       |
| properties | varchar(255) | YES  |     | NULL    |       |
+------------+--------------+------+-----+---------+-------+

MariaDB [testdb]> SHOW CREATE TABLE characters\G
*************************** 1. row ***************************
       Table: characters
Create Table: CREATE TABLE `characters` (
  `id` int(11) NOT NULL,
  `firstname` varchar(32) NOT NULL,
  `lastname` varchar(32) DEFAULT NULL,
  `address` varchar(64) DEFAULT NULL,
  `properties` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci
```

The `status` command shows details about the connection:

```bash
MariaDB [testdb]> status
--------------
Current database:   testdb
Current user:       student@localhost
SSL:                Cipher in use is TLS_AES_256_GCM_SHA384, cert is OK
Server version:     11.8.6-MariaDB-0+deb13u1 from Debian
Connection:         Localhost via UNIX socket
...
```

### Running SQL Statements

We can execute any valid SQL commands directly.

**Always terminate commands with `;`** (or `\G`). If we forget the `;`,
the client shows the prompt `->` and waits for the rest of the statement.

```bash
$ mariadb -u student -p testdb

MariaDB [testdb]> CREATE TABLE user (id INTEGER, username VARCHAR(32), password VARCHAR(64), PRIMARY KEY(id));

MariaDB [testdb]> INSERT INTO user (id, username, password) VALUES (1, 'homer', '2aaab795b3836904f82efc6ca2285d927aed75206214e1da383418eb90c9052f');
MariaDB [testdb]> INSERT INTO user (id, username, password) VALUES (2, 'marge', 'b4b811fa40505329ae871e52f03527c3720c9af7fb8607819658535c5484c41e');
MariaDB [testdb]> INSERT INTO user (id, username, password) VALUES (3, 'bart', '9551dadbf76a27457946e70d1aebebe2132f8d3bce6378d216c11853524dd3a6');
MariaDB [testdb]> INSERT INTO user (id, username, password) VALUES (4, 'lisa', 'd84fe7e07bedb227cffff10009151d96fc944f6a1bd37cff60e8e4626a1eb1c3');
MariaDB [testdb]> INSERT INTO user (id, username, password) VALUES (5, 'maggie', 'aae5be5f6474904b686f639e0fcfd2be440121cd889fa381a94b71750758345e');

MariaDB [testdb]> SELECT * FROM user;
+----+----------+------------------------------------------------------------------+
| id | username | password                                                         |
+----+----------+------------------------------------------------------------------+
|  1 | homer    | 2aaab795b3836904f82efc6ca2285d927aed75206214e1da383418eb90c9052f |
|  2 | marge    | b4b811fa40505329ae871e52f03527c3720c9af7fb8607819658535c5484c41e |
|  3 | bart     | 9551dadbf76a27457946e70d1aebebe2132f8d3bce6378d216c11853524dd3a6 |
|  4 | lisa     | d84fe7e07bedb227cffff10009151d96fc944f6a1bd37cff60e8e4626a1eb1c3 |
|  5 | maggie   | aae5be5f6474904b686f639e0fcfd2be440121cd889fa381a94b71750758345e |
+----+----------+------------------------------------------------------------------+

MariaDB [testdb]> INSERT INTO user (id, username, password) VALUES (1, 'homer', 'x');
ERROR 1062 (23000): Duplicate entry '1' for key 'PRIMARY'

MariaDB [testdb]> UPDATE user SET password='1234567' WHERE id=3;
Query OK, 1 row affected (0.003 sec)
Rows matched: 1  Changed: 1  Warnings: 0

MariaDB [testdb]> DELETE FROM user WHERE id=1;
Query OK, 1 row affected (0.002 sec)

MariaDB [testdb]> DROP TABLE user;
Query OK, 0 rows affected (0.011 sec)

MariaDB [testdb]> exit
```

The primary key ensures that each `id` is unique, so the second insert
of `id = 1` is rejected.

### Privileges

The user `student` only has privileges on the database `testdb`:

```bash
MariaDB [testdb]> SHOW GRANTS;
GRANT USAGE ON *.* TO `student`@`localhost` IDENTIFIED BY PASSWORD '*1308E0...'
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, DROP, INDEX, ALTER ON `testdb`.* TO `student`@`localhost`

MariaDB [testdb]> CREATE DATABASE attackerdb;
ERROR 1044 (42000): Access denied for user 'student'@'localhost' to database 'attackerdb'
```

`USAGE` means "no privileges": the user can log in, but has no global
privileges. Following the **principle of least privilege**, an
application should never connect as the database administrator (`root`).

## Example Database: springfield.sql

The SQL script `springfield.sql` creates a table `characters` with 50
characters from **The Simpsons**:

```sql
CREATE TABLE characters (
    id         INTEGER PRIMARY KEY,
    firstname  VARCHAR(32) NOT NULL,
    lastname   VARCHAR(32),
    address    VARCHAR(64),
    properties VARCHAR(255)
);
```

In contrast to SQLite, we use `VARCHAR(n)` with a **maximum length**
instead of `TEXT`.

The script drops and creates the table, so we can always restore the
original data. We can run it from the command line:

```bash
$ mariadb -u student -p testdb < springfield.sql
```

Alternatively, we can run the script from within the MariaDB client:

```bash
MariaDB [testdb]> source springfield.sql
```

### Example Queries

```bash
$ mariadb -u student -p testdb

MariaDB [testdb]> SELECT id, firstname, lastname, address FROM characters WHERE lastname = 'Simpson';
+----+-----------+----------+-------------------------------+
| id | firstname | lastname | address                       |
+----+-----------+----------+-------------------------------+
|  1 | Homer     | Simpson  | 742 Evergreen Terrace         |
|  2 | Marge     | Simpson  | 742 Evergreen Terrace         |
|  3 | Bart      | Simpson  | 742 Evergreen Terrace         |
|  4 | Lisa      | Simpson  | 742 Evergreen Terrace         |
|  5 | Maggie    | Simpson  | 742 Evergreen Terrace         |
|  6 | Abraham   | Simpson  | Springfield Retirement Castle |
|  7 | Mona      | Simpson  | NULL                          |
+----+-----------+----------+-------------------------------+

MariaDB [testdb]> SELECT id, firstname, lastname FROM characters WHERE lastname IS NULL;
+----+-----------+----------+
| id | firstname | lastname |
+----+-----------+----------+
| 23 | Willie    | NULL     |
| 49 | Lou       | NULL     |
| 50 | Eddie     | NULL     |
+----+-----------+----------+

MariaDB [testdb]> SELECT address, COUNT(*) AS residents FROM characters
    -> GROUP BY address ORDER BY residents DESC LIMIT 4;
+--------------------------+-----------+
| address                  | residents |
+--------------------------+-----------+
| Springfield              |        28 |
| 742 Evergreen Terrace    |         5 |
| 744 Evergreen Terrace    |         3 |
| Springfield State Prison |         2 |
+--------------------------+-----------+

MariaDB [testdb]> SELECT * FROM characters WHERE id = 17\G
*************************** 1. row ***************************
        id: 17
 firstname: Montgomery
  lastname: Burns
   address: Burns Manor
properties: Owner of the nuclear power plant, very old and rich, says "Excellent"

MariaDB [testdb]> exit
```

Note that missing values are stored as `NULL`. To find them, we have to
use `IS NULL`, because a comparison like `lastname = NULL` is never true.

### Output Formats

The MariaDB client has no `.mode json` like SQLite, but we can create
JSON with SQL functions, or change the output format with options:

```bash
$ mariadb -u student -p -N testdb -e "SELECT JSON_OBJECT('id', id, 'firstname', firstname, 'lastname', lastname) FROM characters WHERE id = 17;"
{"id": 17, "firstname": "Montgomery", "lastname": "Burns"}

$ mariadb -u student -p -B testdb -e "SELECT id, firstname, lastname FROM characters WHERE id <= 3;"
id	firstname	lastname
1	Homer	Simpson
2	Marge	Simpson
3	Bart	Simpson

$ mariadb -u student -p -H testdb -e "SELECT id, firstname FROM characters WHERE id = 1;"
<TABLE BORDER=1><TR><TH>id</TH><TH>firstname</TH></TR><TR><TD>1</TD><TD>Homer</TD></TR></TABLE>
```

The batch mode (`-B`) creates tab-separated output, which is useful in
shell scripts.

## References

* [MariaDB Documentation](https://mariadb.com/kb/en/documentation/)
* [mariadb Command-Line Client](https://mariadb.com/kb/en/mariadb-command-line-client/)

*Egon Teiniker, 2017-2026, GPL v3.0*
