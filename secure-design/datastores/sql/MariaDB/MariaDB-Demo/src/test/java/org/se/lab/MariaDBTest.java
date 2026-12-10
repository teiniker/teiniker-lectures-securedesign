package org.se.lab;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

public class MariaDBTest
    extends AbstractJdbcTest
{
    /*
     * Setup: Creates the table demo_user with sample data, so we have
     * something to read during the test. The table is dropped first, in case
     * a previous test run was aborted.
     */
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


    @Test
    public void testConnection() throws SQLException, ClassNotFoundException
    {
        try (Connection conn = getConnection())
        {
            DatabaseMetaData metaData = conn.getMetaData();
            System.out.println("Database: " + metaData.getDatabaseProductName()
                    + " " + metaData.getDatabaseProductVersion());
            System.out.println("Driver  : " + metaData.getDriverName()
                    + " " + metaData.getDriverVersion());

            Assert.assertEquals("MariaDB", metaData.getDatabaseProductName());
        }
    }


    @Test
    public void testFindById() throws SQLException, ClassNotFoundException
    {
        String query = "SELECT id, name, role FROM demo_user WHERE id = ?";
        String foundName = null;
        String foundRole = null;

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

        Assert.assertEquals("homer", foundName);
        Assert.assertEquals("USER", foundRole);
    }


    @Test
    public void testInsertUpdateDelete() throws SQLException, ClassNotFoundException
    {
        try (Connection conn = getConnection())
        {
            try (PreparedStatement pstmt = conn.prepareStatement(
                    "INSERT INTO demo_user (id, name, role) VALUES (?, ?, ?)"))
            {
                pstmt.setInt(1, 3);
                pstmt.setString(2, "smithers");
                pstmt.setString(3, "USER");
                Assert.assertEquals(1, pstmt.executeUpdate());
            }

            try (PreparedStatement pstmt = conn.prepareStatement(
                    "UPDATE demo_user SET role = ? WHERE id = ?"))
            {
                pstmt.setString(1, "ADMIN");
                pstmt.setInt(2, 3);
                Assert.assertEquals(1, pstmt.executeUpdate());
            }
            Assert.assertEquals(List.of("burns", "smithers"), findNamesByRole(conn, "ADMIN"));

            try (PreparedStatement pstmt = conn.prepareStatement(
                    "DELETE FROM demo_user WHERE id = ?"))
            {
                pstmt.setInt(1, 3);
                Assert.assertEquals(1, pstmt.executeUpdate());
            }
            Assert.assertEquals(List.of("burns"), findNamesByRole(conn, "ADMIN"));
        }
    }


    /*
     * SQL injection: string concatenation vs. PreparedStatement
     */

    @Test
    public void testSqlInjection_Statement() throws SQLException, ClassNotFoundException
    {
        String name = "nobody' OR 1=1 #"; // SQL injection

        List<String> names = new ArrayList<>();
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement())
        {
            // VULNERABLE: the user input becomes part of the SQL code
            String sql = "SELECT name FROM demo_user WHERE name = '" + name + "'";
            System.out.println("SQL> " + sql);
            try (ResultSet rs = stmt.executeQuery(sql))
            {
                while (rs.next())
                    names.add(rs.getString("name"));
            }
        }

        // All users are returned
        Assert.assertEquals(List.of("homer", "burns"), names);
    }

    @Test
    public void testSqlInjection_PreparedStatement() throws SQLException, ClassNotFoundException
    {
        String name = "nobody' OR 1=1 #"; // SQL injection

        List<String> names = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(
                     "SELECT name FROM demo_user WHERE name = ?"))
        {
            // SECURE: the user input is passed as a parameter (data only)
            pstmt.setString(1, name);
            try (ResultSet rs = pstmt.executeQuery())
            {
                while (rs.next())
                    names.add(rs.getString("name"));
            }
        }

        // There is no user with this name
        Assert.assertTrue(names.isEmpty());
    }


    /*
     * Least privilege: the database user can only access testdb
     */

    @Test(expected = SQLException.class)
    public void testLeastPrivilege_CreateDatabase() throws SQLException, ClassNotFoundException
    {
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement())
        {
            stmt.execute("CREATE DATABASE attackerdb");
        }
    }

    @Test(expected = SQLException.class)
    public void testLeastPrivilege_ReadSystemTable() throws SQLException, ClassNotFoundException
    {
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement())
        {
            stmt.executeQuery("SELECT User, Password FROM mysql.user");
        }
    }


    /*
     * Helper methods
     */

    private List<String> findNamesByRole(Connection conn, String role) throws SQLException
    {
        List<String> names = new ArrayList<>();
        try (PreparedStatement pstmt = conn.prepareStatement(
                "SELECT name FROM demo_user WHERE role = ? ORDER BY id"))
        {
            pstmt.setString(1, role);
            try (ResultSet rs = pstmt.executeQuery())
            {
                while (rs.next())
                    names.add(rs.getString("name"));
            }
        }
        return names;
    }
}
