package com.devsphere.backend.repository;

import com.devsphere.backend.entity.IssueRecord;
import com.devsphere.backend.dto.ApiDtos.CommentResponse;
import com.devsphere.backend.dto.ApiDtos.IssueActivityResponse;
import com.devsphere.backend.exception.ApiException;
import com.devsphere.backend.domain.IssuePriority;
import com.devsphere.backend.domain.IssueStatus;
import com.devsphere.backend.domain.IssueType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class IssueRepository {
    private static final String COLUMNS = """
            i.id, i.project_id, p.name AS project_name, i.title, i.description, i.issue_type,
            i.priority, i.status, i.reporter_id, reporter.username AS reporter_username,
            i.assignee_id, assignee.username AS assignee_username, i.due_date, i.created_at, i.updated_at
            """;
    private static final String FROM = """
            FROM issues i JOIN projects p ON p.id = i.project_id
            JOIN users reporter ON reporter.id = i.reporter_id
            LEFT JOIN users assignee ON assignee.id = i.assignee_id
            JOIN project_members viewer ON viewer.project_id = i.project_id AND viewer.user_id = ?
            """;
    private static final RowMapper<IssueRecord> MAPPER = (rs, row) -> new IssueRecord(
            rs.getLong("id"), rs.getLong("project_id"), rs.getString("project_name"), rs.getString("title"),
            rs.getString("description"), IssueType.valueOf(rs.getString("issue_type")),
            IssuePriority.valueOf(rs.getString("priority")), IssueStatus.valueOf(rs.getString("status")),
            rs.getLong("reporter_id"), rs.getString("reporter_username"),
            rs.getObject("assignee_id", Long.class), rs.getString("assignee_username"),
            rs.getObject("due_date", LocalDate.class), localDateTime(rs.getTimestamp("created_at")),
            localDateTime(rs.getTimestamp("updated_at"))
    );

    private final JdbcTemplate jdbc;

    public IssueRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long countForUser(long userId, String search, IssueStatus status, IssuePriority priority,
                             IssueType issueType, Long assigneeId) {
        QueryParts query = conditions(userId, null, search, status, priority, issueType, assigneeId);
        Long result = jdbc.queryForObject("SELECT COUNT(*) " + FROM + query.where(), Long.class, query.args().toArray());
        return result == null ? 0 : result;
    }

    public List<IssueRecord> findForUser(long userId, String search, IssueStatus status, IssuePriority priority,
                                         IssueType issueType, Long assigneeId, int limit, int offset) {
        QueryParts query = conditions(userId, null, search, status, priority, issueType, assigneeId);
        List<Object> args = new ArrayList<>(query.args());
        args.add(limit);
        args.add(offset);
        return jdbc.query("SELECT " + COLUMNS + " " + FROM + query.where()
                + " ORDER BY i.updated_at DESC, i.created_at DESC LIMIT ? OFFSET ?", MAPPER, args.toArray());
    }

    public long countForProject(long userId, long projectId) {
        Long result = jdbc.queryForObject("SELECT COUNT(*) " + FROM + " WHERE i.project_id = ?",
                Long.class, userId, projectId);
        return result == null ? 0 : result;
    }

    public List<IssueRecord> findForProject(long userId, long projectId, int limit, int offset) {
        return jdbc.query("SELECT " + COLUMNS + " " + FROM
                        + " WHERE i.project_id = ? ORDER BY i.updated_at DESC, i.created_at DESC LIMIT ? OFFSET ?",
                MAPPER, userId, projectId, limit, offset);
    }

    public Optional<IssueRecord> findById(long userId, long issueId) {
        return jdbc.query("SELECT " + COLUMNS + " " + FROM + " WHERE i.id = ?", MAPPER, userId, issueId)
                .stream().findFirst();
    }

    public long create(long reporterId, long projectId, String title, String description, IssueType type,
                       IssuePriority priority, IssueStatus status, Long assigneeId, LocalDate dueDate) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO issues (project_id, title, description, issue_type, priority, status, reporter_id, assignee_id, due_date)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, projectId);
            statement.setString(2, title);
            statement.setString(3, blankToNull(description));
            statement.setString(4, type.name());
            statement.setString(5, priority.name());
            statement.setString(6, status.name());
            statement.setLong(7, reporterId);
            if (assigneeId == null) statement.setNull(8, Types.BIGINT); else statement.setLong(8, assigneeId);
            if (dueDate == null) statement.setNull(9, Types.DATE); else statement.setObject(9, dueDate);
            return statement;
        }, keys);
        Number key = keys.getKey();
        if (key == null) throw new IllegalStateException("The database did not return an issue identifier.");
        addActivity(key.longValue(), reporterId, "ISSUE_CREATED", null, title);
        return key.longValue();
    }

    public void update(long issueId, long actorId, IssueRecord old, String title, String description,
                       IssueType type, IssuePriority priority, IssueStatus status, Long assigneeId, LocalDate dueDate) {
        int updated = jdbc.update("""
                UPDATE issues
                SET title = ?, description = ?, issue_type = ?, priority = ?, status = ?, assignee_id = ?, due_date = ?
                WHERE id = ? AND EXISTS (
                    SELECT 1 FROM project_members
                    WHERE project_id = issues.project_id AND user_id = ?
                )
                """, title, blankToNull(description), type.name(), priority.name(), status.name(), assigneeId, dueDate,
                issueId, actorId);
        if (updated == 0) throw ApiException.notFound("Issue was not found.");
        if (old.priority() != priority) addActivity(issueId, actorId, "PRIORITY_CHANGED", old.priority().name(), priority.name());
        if (old.status() != status) addActivity(issueId, actorId, "STATUS_CHANGED", old.status().name(), status.name());
        if (!java.util.Objects.equals(old.assigneeId(), assigneeId))
            addActivity(issueId, actorId, "ASSIGNEE_CHANGED", old.assigneeUsername(), assigneeId == null ? null : String.valueOf(assigneeId));
    }

    public List<CommentResponse> comments(long issueId) {
        return jdbc.query("""
                SELECT c.id, c.user_id, u.username, c.comment, c.created_at
                FROM issue_comments c JOIN users u ON u.id = c.user_id
                WHERE c.issue_id = ? ORDER BY c.created_at, c.id
                """, (rs, row) -> new CommentResponse(rs.getLong("id"), rs.getLong("user_id"),
                rs.getString("username"), rs.getString("comment"), localDateTime(rs.getTimestamp("created_at"))), issueId);
    }

    public long addComment(long issueId, long userId, String comment) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO issue_comments (issue_id, user_id, comment) VALUES (?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, issueId);
            statement.setLong(2, userId);
            statement.setString(3, comment);
            return statement;
        }, keys);
        Number key = keys.getKey();
        if (key == null) throw new IllegalStateException("The database did not return a comment identifier.");
        addActivity(issueId, userId, "COMMENT_ADDED", null, truncateActivityValue(comment));
        return key.longValue();
    }

    public List<IssueActivityResponse> activities(long issueId) {
        return jdbc.query("""
                SELECT a.id, a.user_id, u.username, a.action_type, a.old_value, a.new_value, a.created_at
                FROM issue_activity a JOIN users u ON u.id = a.user_id
                WHERE a.issue_id = ? ORDER BY a.created_at, a.id
                """, (rs, row) -> new IssueActivityResponse(rs.getLong("id"), rs.getLong("user_id"),
                rs.getString("username"), rs.getString("action_type"), rs.getString("old_value"),
                rs.getString("new_value"), localDateTime(rs.getTimestamp("created_at"))), issueId);
    }

    private void addActivity(long issueId, long userId, String action, String oldValue, String newValue) {
        jdbc.update("""
                INSERT INTO issue_activity (issue_id, user_id, action_type, old_value, new_value)
                VALUES (?, ?, ?, ?, ?)
                """, issueId, userId, action, oldValue, newValue);
    }

    private QueryParts conditions(long userId, Long projectId, String search, IssueStatus status,
                                  IssuePriority priority, IssueType type, Long assigneeId) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        List<Object> args = new ArrayList<>();
        args.add(userId);
        if (projectId != null) {
            where.append(" AND i.project_id = ? ");
            args.add(projectId);
        }
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.trim() + "%";
            where.append(" AND (i.title LIKE ? OR CAST(i.id AS CHAR) = ?) ");
            args.add(pattern);
            args.add(search.trim());
        }
        if (status != null) { where.append(" AND i.status = ? "); args.add(status.name()); }
        if (priority != null) { where.append(" AND i.priority = ? "); args.add(priority.name()); }
        if (type != null) { where.append(" AND i.issue_type = ? "); args.add(type.name()); }
        if (assigneeId != null) { where.append(" AND i.assignee_id = ? "); args.add(assigneeId); }
        return new QueryParts(where.toString(), args);
    }

    private record QueryParts(String where, List<Object> args) {
    }

    private static LocalDateTime localDateTime(Timestamp value) {
        return value == null ? null : value.toLocalDateTime();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String truncateActivityValue(String value) {
        int codePoints = value.codePointCount(0, value.length());
        if (codePoints <= 500) return value;
        return value.substring(0, value.offsetByCodePoints(0, 500));
    }
}
