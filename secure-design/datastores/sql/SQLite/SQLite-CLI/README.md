# SQLite Command Line 

The **SQLite command-line interface (CLI)** is a simple, interactive shell allowing us 
to manage, explore, and manipulate SQLite databases directly from the terminal.

In the SQLite CLI, there are two types of commands:

* **Meta-commands**: Begin with a period (`.`) and manage the SQLite CLI itself.
* **SQL statements**: Standard SQL queries (end with semicolons `;`).


### Meta-commands

| Command             | Description                                          |
|---------------------|------------------------------------------------------|
| `.help`             | Lists available CLI commands                         |
| `.tables`           | Lists all tables in the current database             |
| `.schema`           | Shows the SQL CREATE statements for tables and views |
| `.schema tablename` | Shows schema for a specific table                    |
| `.databases`        | Lists attached databases                             |
| `.mode MODE`        | Sets output format (`csv`, `column`, `json`, etc.)   |
| `.headers on/off`   | Toggles column headers on/off in output              |
| `.exit` or `.quit`  | Exits the SQLite CLI                                 |
| `.read filename`    | Executes SQL commands from a file                    |
| `.output filename`  | Redirects output of commands to a file               |
| `.import FILE TABLE`| Imports data from FILE into TABLE                    |


```bash
$ sqlite3 test.db

sqlite> .tables
user

sqlite> .schema user
CREATE TABLE IF NOT EXISTS "user" (
        "id"    INTEGER,
        "username"      TEXT,
        "password"      TEXT,
        PRIMARY KEY("id")
);

.quit
```

### Running SQL Statements

We can execute any valid SQL commands directly. 

**Always terminate commands with `;`**

```bash
$ sqlite3 test.db

sqlite> CREATE TABLE user (id INTEGER, username TEXT, password TEXT, PRIMARY KEY(id));

sqlite> INSERT INTO user (id,username, password) VALUES (1, 'homer', '2aaab795b3836904f82efc6ca2285d927aed75206214e1da383418eb90c9052f');
sqlite> INSERT INTO user (id,username, password) VALUES (1, 'homer', '2aaab795b3836904f82efc6ca2285d927aed75206214e1da383418eb90c9052f');
sqlite> INSERT INTO user (id,username, password) VALUES (2, 'marge', 'b4b811fa40505329ae871e52f03527c3720c9af7fb8607819658535c5484c41e');
sqlite> INSERT INTO user (id,username, password) VALUES (3, 'bart', '9551dadbf76a27457946e70d1aebebe2132f8d3bce6378d216c11853524dd3a6');
sqlite> INSERT INTO user (id,username, password) VALUES (4, 'lisa', 'd84fe7e07bedb227cffff10009151d96fc944f6a1bd37cff60e8e4626a1eb1c3'););
sqlite> INSERT INTO user (id,username, password) VALUES (5, 'maggie', 'aae5be5f6474904b686f639e0fcfd2be440121cd889fa381a94b71750758345e');
 
sqlite> SELECT * FROM user;
1|homer|2aaab795b3836904f82efc6ca2285d927aed75206214e1da383418eb90c9052f
2|marge|b4b811fa40505329ae871e52f03527c3720c9af7fb8607819658535c5484c41e
3|bart|9551dadbf76a27457946e70d1aebebe2132f8d3bce6378d216c11853524dd3a6
4|lisa|d84fe7e07bedb227cffff10009151d96fc944f6a1bd37cff60e8e4626a1eb1c3
5|maggie|aae5be5f6474904b686f639e0fcfd2be440121cd889fa381a94b71750758345e

sqlite> UPDATE user SET password=1234567 WHERE id=3;

sqlite> DELETE FROM user WHERE id=1;

sqlite> DROP TABLE user;

sqlite> .quit
```

## Example Database: springfield.db

The database `springfield.db` contains a table `characters` with 50
characters from **The Simpsons**:

```sql
CREATE TABLE characters (
    id         INTEGER PRIMARY KEY,
    firstname  TEXT NOT NULL,
    lastname   TEXT,
    address    TEXT,
    properties TEXT
);
```

* `firstname` is required (`NOT NULL`), all other columns are optional.
* `address` is the known address, if there is one (e.g.
    `742 Evergreen Terrace`), otherwise a place (e.g. `Moe's Tavern`) or
    just `Springfield`.
* `properties` is a short description of the character's role and
    typical traits.

The database is created by the SQL script `springfield.sql`. The script
drops and creates the table, so we can always restore the original data:

```bash
$ sqlite3 springfield.db < springfield.sql
```

Alternatively, we can run the script from within the SQLite CLI:

```bash
sqlite> .read springfield.sql
```

### Example Queries

```bash
$ sqlite3 springfield.db

sqlite> .mode column
sqlite> .headers on

sqlite> SELECT id, firstname, lastname, address FROM characters WHERE lastname = 'Simpson';
id  firstname  lastname  address
--  ---------  --------  -----------------------------
1   Homer      Simpson   742 Evergreen Terrace
2   Marge      Simpson   742 Evergreen Terrace
3   Bart       Simpson   742 Evergreen Terrace
4   Lisa       Simpson   742 Evergreen Terrace
5   Maggie     Simpson   742 Evergreen Terrace
6   Abraham    Simpson   Springfield Retirement Castle
7   Mona       Simpson

sqlite> SELECT id, firstname, lastname FROM characters WHERE lastname IS NULL;
id  firstname  lastname
--  ---------  --------
23  Willie
49  Lou
50  Eddie

sqlite> SELECT address, count(*) AS residents FROM characters
   ...> GROUP BY address ORDER BY residents DESC LIMIT 4;
address                   residents
------------------------  ---------
Springfield               28
742 Evergreen Terrace     5
744 Evergreen Terrace     3
Springfield State Prison  2

sqlite> .mode json
sqlite> SELECT id, firstname, lastname FROM characters WHERE id = 17;
[{"id":17,"firstname":"Montgomery","lastname":"Burns"}]

sqlite> .quit
```

Note that missing values are stored as `NULL`. To find them, we have to
use `IS NULL`, because a comparison like `lastname = NULL` is never true.

## References

* [SQLite Homepage](https://www.sqlite.org/)
* [SQLite Documentation](https://www.sqlite.org/docs.html)

*Egon Teiniker, 2017-2026, GPL v3.0*