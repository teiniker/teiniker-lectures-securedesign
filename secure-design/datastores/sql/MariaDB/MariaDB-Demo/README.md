# MariaDB Demo

**MariaDB** is an open-source relational database server, originally a
fork of MySQL. In contrast to SQLite, which stores a database in a single
file, MariaDB runs as a **separate server process**. Clients connect over
the network (or a local socket) and must **authenticate** with a username
and a password.

This example shows how to access a MariaDB database from Java using JDBC
and the **MariaDB Connector/J** driver.

## Setup

We activate the MariaDB server:

```bash
$ sudo systemctl start mariadb

$ sudo systemctl status mariadb 
```

## Configuration

The connection settings are stored in `jdbc.properties`:

```properties
jdbc.url=jdbc:mariadb://localhost:3306/testdb
jdbc.username=student
jdbc.password=student
```

Because this file contains **credentials**, it is listed in `.gitignore`.
The repository only contains the file `jdbc.properties.template`, which
we copy and adapt:

```bash
$ cp jdbc.properties.template jdbc.properties
```

The Maven dependency for the JDBC driver is:

```xml
<dependency>
    <groupId>org.mariadb.jdbc</groupId>
    <artifactId>mariadb-java-client</artifactId>
    <version>3.5.11</version>
</dependency>
```

Since JDBC 4, the driver is loaded automatically, so we don't need
`Class.forName()` anymore.


## Run the Tests

```bash
$ mvn test

Database: MariaDB 11.8.6-MariaDB-0+deb13u1 from Debian
Driver  : MariaDB Connector/J 3.5.11
...
Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
```

`MariaDBTest` extends `AbstractJdbcTest`, which uses the `JdbcHelper`
(the same classes as in `SQLInjection`). The `JdbcHelper` reads the
connection settings from `jdbc.properties` and executes SQL scripts.

Before each test, the table `demo_user` is created with two users, and
after each test, the table is dropped again:

```Java
    @Before
    public void setup()
    {
        executeSqlScript("sql/dropDemoUserTable.sql");
        executeSqlScript("sql/createDemoUserTable.sql");
        executeSqlScript("sql/insertDemoUserTable.sql");
    }

    @After
    public void teardown()
    {
        executeSqlScript("sql/dropDemoUserTable.sql");
    }
```

The table is also dropped **before** each test, in case a previous test
run was aborted. The SQL scripts are stored in the `sql` directory:

```sql
CREATE TABLE demo_user
(
    id INTEGER PRIMARY KEY,
    name VARCHAR(64) NOT NULL,
    role VARCHAR(16) NOT NULL
);

INSERT INTO demo_user (id, name, role) VALUES (1, 'homer', 'USER');
INSERT INTO demo_user (id, name, role) VALUES (2, 'burns', 'ADMIN');

DROP TABLE IF EXISTS demo_user;
```

Note that the `JdbcHelper` splits a script at each `;` and joins the lines
of a statement **without a space**. Therefore, a line break must be placed
after a `,`, `(`, or `)`, but never between two words.

The connection is provided by `getConnection()` of `AbstractJdbcTest`.

### Accessing the Database

All queries with user data use a `PreparedStatement`. Resources like
`Connection`, `PreparedStatement`, and `ResultSet` are closed
automatically by **try-with-resources**:

```Java
    String query = "SELECT id, name, role FROM demo_user WHERE id = ?";

    try (Connection conn = getConnection();
         PreparedStatement pstmt = conn.prepareStatement(query))
    {
        pstmt.setInt(1, 1);
        try (ResultSet rs = pstmt.executeQuery())
        {
            if (rs.next())
            {
                foundName = rs.getString("name");
                foundRole = rs.getString("role");
            }
        }
    }
```

`testInsertUpdateDelete` shows the same pattern for `INSERT`, `UPDATE`,
and `DELETE` statements with `executeUpdate()`.

### SQL Injection

If a query is built by **string concatenation**, the user input becomes
part of the SQL code. In MariaDB, `#` starts a comment, so an attacker can
cut off the rest of the query:

```Java
    String name = "nobody' OR 1=1 #"; // SQL injection
    String sql = "SELECT name FROM demo_user WHERE name = '" + name + "'";
```
```
SQL> SELECT name FROM demo_user WHERE name = 'nobody' OR 1=1 #'
```

The condition `OR 1=1` is always true, so **all users** are returned
(`testSqlInjection_Statement`).

With a `PreparedStatement`, the same input is passed as a **parameter**.
It is treated as data only and never interpreted as SQL code, so no user
is found (`testSqlInjection_PreparedStatement`):

```Java
    PreparedStatement pstmt = conn.prepareStatement(
            "SELECT name FROM demo_user WHERE name = ?");
    pstmt.setString(1, name);
```

### Least Privilege

The user `student` only has privileges on `testdb`. Even if an attacker
can inject SQL, the damage is limited to this database:

```
CREATE DATABASE attackerdb
ERROR 1044 (42000): Access denied for user 'student'@'localhost' to database 'attackerdb'

SELECT User, Password FROM mysql.user
ERROR 1142 (42000): SELECT command denied to user 'student'@'localhost' for table `mysql`.`user`
```

The tests `testLeastPrivilege_CreateDatabase` and
`testLeastPrivilege_ReadSystemTable` expect these `SQLException`s.

An application should never connect as the database administrator
(`root`). If the application only reads data, the user should only get
the `SELECT` privilege.

## References

* [MariaDB Documentation](https://mariadb.com/kb/en/documentation/)
* [MariaDB Connector/J](https://mariadb.com/kb/en/about-mariadb-connector-j/)

*Egon Teiniker, 2017-2026, GPL v3.0*
