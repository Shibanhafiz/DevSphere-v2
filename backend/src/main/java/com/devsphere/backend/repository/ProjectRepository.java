package com.devsphere.backend.repository;

import com.devsphere.backend.entity.ProjectRecord;
import com.devsphere.backend.dto.ApiDtos.MemberResponse;
import com.devsphere.backend.domain.ProjectStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class ProjectRepository {
    private static final String SELECT_COLUMNS = """
            p.id, p.name, p.description, p.category, p.technologies, p.github_url, p.owner_id,
            owner.username AS owner_username, p.status,
            (SELECT COUNT(*) FROM project_members member_count_rows WHERE member_count_rows.project_id = p.id) AS member_count,
            p.created_at, p.updated_at
            """;
    private static final RowMapper<ProjectRecord> PROJECT_MAPPER = (rs, row) -> new ProjectRecord(
            rs.getLong("id"), rs.getString("name"), rs.getString("description"), rs.getString("category"),
            rs.getString("technologies"), rs.getString("github_url"), rs.getLong("owner_id"),
            rs.getString("owner_username"), ProjectStatus.valueOf(rs.getString("status")),
            rs.getInt("member_count"), localDateTime(rs.getTimestamp("created_at")),
            localDateTime(rs.getTimestamp("updated_at"))
    );

    private final JdbcTemplate jdbc;

    public ProjectRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long countForMember(long userId) {
        Long result = jdbc.queryForObject("""
                SELECT COUNT(*) FROM projects p
                JOIN project_members pm ON pm.project_id = p.id
                WHERE pm.user_id = ?
                """, Long.class, userId);
        return result == null ? 0 : result;
    }

    public List<ProjectRecord> findForMember(long userId, int limit, int offset) {
        return jdbc.query("""
                SELECT %s FROM projects p
                JOIN users owner ON owner.id = p.owner_id
                JOIN project_members viewer ON viewer.project_id = p.id AND viewer.user_id = ?
                ORDER BY p.updated_at DESC, p.created_at DESC
                LIMIT ? OFFSET ?
                """.formatted(SELECT_COLUMNS), PROJECT_MAPPER, userId, limit, offset);
    }

    public Optional<ProjectRecord> findForMember(long projectId, long userId) {
        return jdbc.query("""
                SELECT %s FROM projects p JOIN users owner ON owner.id = p.owner_id
                WHERE p.id = ? AND EXISTS (
                    SELECT 1 FROM project_members viewer WHERE viewer.project_id = p.id AND viewer.user_id = ?
                )
                """.formatted(SELECT_COLUMNS), PROJECT_MAPPER, projectId, userId).stream().findFirst();
    }

    public Optional<ProjectRecord> findById(long projectId) {
        return jdbc.query("""
                SELECT %s FROM projects p JOIN users owner ON owner.id = p.owner_id WHERE p.id = ?
                """.formatted(SELECT_COLUMNS), PROJECT_MAPPER, projectId).stream().findFirst();
    }

    public long create(long ownerId, String name, String description, String category,
                       String technologies, String githubUrl, ProjectStatus status) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO projects (name, description, category, technologies, github_url, owner_id, status)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, name);
            statement.setString(2, blankToNull(description));
            statement.setString(3, blankToNull(category));
            statement.setString(4, blankToNull(technologies));
            statement.setString(5, blankToNull(githubUrl));
            statement.setLong(6, ownerId);
            statement.setString(7, status.name());
            return statement;
        }, keys);
        Number id = keys.getKey();
        if (id == null) throw new IllegalStateException("The database did not return a project identifier.");
        jdbc.update("INSERT INTO project_members (project_id, user_id, role) VALUES (?, ?, 'OWNER')", id.longValue(), ownerId);
        return id.longValue();
    }

    public void update(long id, String name, String description, String category,
                       String technologies, String githubUrl, ProjectStatus status) {
        jdbc.update("""
                UPDATE projects
                SET name = ?, description = ?, category = ?, technologies = ?, github_url = ?, status = ?
                WHERE id = ?
                """, name, blankToNull(description), blankToNull(category), blankToNull(technologies),
                blankToNull(githubUrl), status.name(), id);
    }

    public List<MemberResponse> findMembers(long projectId) {
        return jdbc.query("""
                SELECT u.id, u.full_name, u.username, pm.role, pm.joined_at
                FROM project_members pm JOIN users u ON u.id = pm.user_id
                WHERE pm.project_id = ?
                ORDER BY CASE WHEN pm.role = 'OWNER' THEN 0 ELSE 1 END, u.username
                """, (rs, row) -> new MemberResponse(rs.getLong("id"), rs.getString("full_name"),
                rs.getString("username"), rs.getString("role"), localDateTime(rs.getTimestamp("joined_at"))), projectId);
    }

    public boolean isMember(long projectId, long userId) {
        Integer result = jdbc.query("SELECT 1 FROM project_members WHERE project_id = ? AND user_id = ?",
                rs -> rs.next() ? 1 : 0, projectId, userId);
        return result != null;
    }

    public boolean isOwner(long projectId, long userId) {
        Integer result = jdbc.query("SELECT 1 FROM projects WHERE id = ? AND owner_id = ?",
                rs -> rs.next() ? 1 : 0, projectId, userId);
        return result != null;
    }

    public Optional<Long> findUserId(String usernameOrEmail) {
        return jdbc.query("SELECT id FROM users WHERE username = ? OR LOWER(email) = LOWER(?)",
                rs -> rs.next() ? Optional.of(rs.getLong("id")) : Optional.empty(),
                usernameOrEmail.trim(), usernameOrEmail.trim());
    }

    public void addMember(long projectId, long userId) {
        jdbc.update("INSERT INTO project_members (project_id, user_id, role) VALUES (?, ?, 'MEMBER')",
                projectId, userId);
    }

    public boolean removeMember(long projectId, long userId) {
        return jdbc.update("DELETE FROM project_members WHERE project_id = ? AND user_id = ? AND role = 'MEMBER'",
                projectId, userId) > 0;
    }

    public void detachContributions(long projectId) {
        jdbc.update("UPDATE contribution_activities SET project_id = NULL, issue_id = NULL WHERE project_id = ?",
                projectId);
    }

    public void delete(long projectId) {
        jdbc.update("DELETE FROM projects WHERE id = ?", projectId);
    }

    public boolean exists(long id) {
        Integer result = jdbc.query("SELECT 1 FROM projects WHERE id = ?", rs -> rs.next() ? 1 : 0, id);
        return result != null;
    }

    private static LocalDateTime localDateTime(Timestamp value) {
        return value == null ? null : value.toLocalDateTime();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
