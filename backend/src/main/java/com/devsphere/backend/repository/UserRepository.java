package com.devsphere.backend.repository;

import com.devsphere.backend.entity.UserRecord;
import com.devsphere.backend.security.UserPrincipal;
import com.devsphere.backend.domain.ProfileVisibility;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public class UserRepository {
    private static final String COLUMNS = """
            id, full_name, username, email, password_hash, skills, professional_headline,
            biography, github_url, linkedin_url, portfolio_url, profile_visibility, created_at
            """;
    private static final RowMapper<UserRecord> MAPPER = (rs, row) -> new UserRecord(
            rs.getLong("id"),
            rs.getString("full_name"),
            rs.getString("username"),
            rs.getString("email"),
            rs.getString("password_hash"),
            rs.getString("skills"),
            rs.getString("professional_headline"),
            rs.getString("biography"),
            rs.getString("github_url"),
            rs.getString("linkedin_url"),
            rs.getString("portfolio_url"),
            ProfileVisibility.valueOf(rs.getString("profile_visibility")),
            toLocalDateTime(rs.getTimestamp("created_at"))
    );

    private final JdbcTemplate jdbc;

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<UserPrincipal> findByUsernameOrEmail(String value) {
        return jdbc.query("""
                SELECT id, full_name, username, email, password_hash, skills
                FROM users
                WHERE username = ? OR LOWER(email) = LOWER(?)
                """, (rs, row) -> new UserPrincipal(rs.getLong("id"), rs.getString("full_name"),
                rs.getString("username"), rs.getString("email"), rs.getString("password_hash"),
                rs.getString("skills")), value.trim(), value.trim()).stream().findFirst();
    }

    public Optional<UserRecord> findById(long id) {
        return jdbc.query("SELECT " + COLUMNS + " FROM users WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    public Optional<UserRecord> findByUsername(String username) {
        return jdbc.query("SELECT " + COLUMNS + " FROM users WHERE username = ?", MAPPER, username).stream().findFirst();
    }

    public boolean existsByUsernameOrEmail(String username, String email) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE username = ? OR LOWER(email) = LOWER(?)",
                Integer.class, username, email
        );
        return count != null && count > 0;
    }

    public UserRecord create(String fullName, String username, String email, String passwordHash, String skills) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO users (full_name, username, email, password_hash, skills)
                    VALUES (?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, fullName);
            statement.setString(2, username);
            statement.setString(3, email);
            statement.setString(4, passwordHash);
            statement.setString(5, blankToNull(skills));
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) throw new IllegalStateException("The database did not return a user identifier.");
        return findById(key.longValue()).orElseThrow(() -> new IllegalStateException("Created user could not be loaded."));
    }

    public void updateProfile(long id, String fullName, String headline, String biography, String skills,
                              String github, String linkedin, String portfolio, ProfileVisibility visibility) {
        jdbc.update("""
                UPDATE users
                SET full_name = ?, professional_headline = ?, biography = ?, skills = ?,
                    github_url = ?, linkedin_url = ?, portfolio_url = ?, profile_visibility = ?
                WHERE id = ?
                """, fullName, blankToNull(headline), blankToNull(biography), blankToNull(skills),
                blankToNull(github), blankToNull(linkedin), blankToNull(portfolio), visibility.name(), id);
    }

    public void updateSkills(long id, String skills) {
        jdbc.update("UPDATE users SET skills = ? WHERE id = ?", blankToNull(skills), id);
    }

    public long count() {
        Long result = jdbc.queryForObject("SELECT COUNT(*) FROM users", Long.class);
        return result == null ? 0 : result;
    }

    private static LocalDateTime toLocalDateTime(Timestamp value) {
        return value == null ? null : value.toLocalDateTime();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
