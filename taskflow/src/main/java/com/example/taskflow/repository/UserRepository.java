
package com.example.taskflow.repository;

import java.util.List;
import java.util.Map;

import com.example.taskflow.model.User;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository {

    private final JdbcTemplate jdbcTemplate;

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public int saveUser(User user) {
        String sql = """
                INSERT INTO users (name, email, password, role)
                VALUES (?, ?, ?, ?)
                """;

        return jdbcTemplate.update(
                sql,
                user.getName(),
                user.getEmail(),
                user.getPassword(),
                user.getRole()
        );
    }

    public User findByEmail(String email) {
        String sql = "SELECT * FROM users WHERE email = ?";

        return jdbcTemplate.query(
                sql,
                rs -> {
                    if (rs.next()) {
                        return new User(
                                rs.getInt("id"),
                                rs.getString("name"),
                                rs.getString("email"),
                                rs.getString("password"),
                                rs.getString("role")
                        );
                    }
                    return null;
                },
                email
        );
    }

    // Get employees without exposing passwords
    public List<Map<String, Object>> findAllEmployees() {

        String sql = """
                SELECT id, name, email
                FROM users
                WHERE role = 'EMPLOYEE'
                ORDER BY name
                """;

        return jdbcTemplate.queryForList(sql);
    }
}
