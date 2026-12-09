package org.se.lab;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository
{
    private static final Logger logger = LoggerFactory.getLogger(UserRepository.class);

    private final JdbcTemplate jdbcTemplate;

    public UserRepository(JdbcTemplate jdbcTemplate)
    {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<User> findByUsername(String username)
    {
        // VULNERABLE: the SQL query is built by string concatenation,
        // which allows SQL injection. This is done on purpose to
        // demonstrate the attack!
        String sql = "SELECT id, username, email FROM users WHERE username = '" + username + "'";
        logger.info(sql);

        return jdbcTemplate.query(sql, (rs, rowNum) ->
                new User(rs.getInt(1), rs.getString(2), rs.getString(3)));
    }
}
