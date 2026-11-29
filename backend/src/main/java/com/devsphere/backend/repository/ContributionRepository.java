package com.devsphere.backend.repository;

import com.devsphere.backend.dto.ApiDtos.ContributionActivityResponse;
import com.devsphere.backend.dto.ApiDtos.ContributionDayResponse;
import com.devsphere.backend.dto.ApiDtos.ContributionSummaryResponse;
import com.devsphere.backend.dto.ApiDtos.LeaderboardResponse;
import com.devsphere.backend.dto.ApiDtos.PageResponse;
import com.devsphere.backend.util.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class ContributionRepository {
    private static final Map<String, Integer> POINTS = Map.of(
            "PROJECT_CREATED", 15,
            "ISSUE_CREATED", 5,
            "ISSUE_RESOLVED", 15,
            "ISSUE_CLOSED", 5,
            "COMMENT_ADDED", 2,
            "PROJECT_COMPLETED", 20,
            "ISSUE_STATUS_CHANGED", 2
    );

    private final JdbcTemplate jdbc;

    public ContributionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean record(long userId, Long projectId, Long issueId, String type, String eventKey) {
        int points = POINTS.getOrDefault(type, 0);
        return jdbc.update("""
                INSERT INTO contribution_activities
                (user_id, project_id, issue_id, activity_type, points, event_key)
                VALUES (?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE id = id
                """, userId, projectId, issueId, type, points, eventKey) > 0;
    }

    public ContributionSummaryResponse summary(long userId) {
        Map<String, Integer> breakdown = new LinkedHashMap<>();
        int total = 0;
        int activities = 0;
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT activity_type, SUM(points) AS points, COUNT(*) AS activity_count
                FROM contribution_activities WHERE user_id = ? GROUP BY activity_type
                """, userId);
        for (Map<String, Object> row : rows) {
            int points = ((Number) row.get("points")).intValue();
            int count = ((Number) row.get("activity_count")).intValue();
            breakdown.put((String) row.get("activity_type"), points);
            total += points;
            activities += count;
        }
        return new ContributionSummaryResponse(total, activities, breakdown);
    }

    public List<ContributionActivityResponse> recent(long userId, int limit) {
        return jdbc.query("""
                SELECT id, activity_type, points, created_at, project_id, issue_id
                FROM contribution_activities WHERE user_id = ?
                ORDER BY created_at DESC, id DESC LIMIT ?
                """, (rs, row) -> new ContributionActivityResponse(rs.getLong("id"),
                rs.getString("activity_type"), rs.getInt("points"), localDateTime(rs.getTimestamp("created_at")),
                rs.getObject("project_id", Long.class), rs.getObject("issue_id", Long.class)), userId, limit);
    }

    public List<ContributionDayResponse> heatmap(long userId, LocalDate from, LocalDate toExclusive) {
        return jdbc.query("""
                SELECT DATE(created_at) AS activity_date, COUNT(*) AS activity_count,
                       COALESCE(SUM(points), 0) AS total_points,
                       GROUP_CONCAT(DISTINCT activity_type ORDER BY activity_type SEPARATOR ', ') AS activity_types
                FROM contribution_activities
                WHERE user_id = ? AND created_at >= ? AND created_at < ?
                GROUP BY DATE(created_at) ORDER BY activity_date
                """, (rs, row) -> {
            String types = rs.getString("activity_types");
            List<String> activityTypes = types == null || types.isBlank()
                    ? List.of() : List.of(types.split(", "));
            return new ContributionDayResponse(rs.getDate("activity_date").toLocalDate(),
                    rs.getInt("activity_count"), rs.getInt("total_points"), activityTypes);
        }, userId, Timestamp.valueOf(from.atStartOfDay()), Timestamp.valueOf(toExclusive.atStartOfDay()));
    }

    public long leaderboardCount(Long projectId, long viewerId) {
        String scope = projectId == null ? "" : """
                AND EXISTS (SELECT 1 FROM project_members scope_member
                            WHERE scope_member.project_id = ? AND scope_member.user_id = u.id)
                """;
        String sql = "SELECT COUNT(*) FROM users u WHERE (u.profile_visibility = 'PUBLIC' OR u.id = ?) " + scope;
        Long count = projectId == null
                ? jdbc.queryForObject(sql, Long.class, viewerId)
                : jdbc.queryForObject(sql, Long.class, viewerId, projectId);
        return count == null ? 0 : count;
    }

    public List<LeaderboardResponse> leaderboard(Long projectId, long viewerId, PageRequest page) {
        String contributionsJoin = projectId == null
                ? "c.user_id = u.id"
                : "c.user_id = u.id AND c.project_id = ?";
        String memberScope = projectId == null ? "" : """
                AND EXISTS (SELECT 1 FROM project_members scope_member
                            WHERE scope_member.project_id = ? AND scope_member.user_id = u.id)
                """;
        String sql = """
                SELECT u.full_name, u.username, COALESCE(SUM(c.points), 0) AS score, COUNT(c.id) AS activity_count,
                       ROW_NUMBER() OVER (ORDER BY COALESCE(SUM(c.points), 0) DESC, COUNT(c.id) DESC, u.username) AS rank_number
                FROM users u LEFT JOIN contribution_activities c ON %s
                WHERE (u.profile_visibility = 'PUBLIC' OR u.id = ?) %s
                GROUP BY u.id, u.full_name, u.username
                ORDER BY score DESC, activity_count DESC, u.username
                LIMIT ? OFFSET ?
                """.formatted(contributionsJoin, memberScope);
        List<Object> args = new ArrayList<>();
        if (projectId != null) args.add(projectId);
        args.add(viewerId);
        if (projectId != null) args.add(projectId);
        args.add(page.size());
        args.add(page.offset());
        return jdbc.query(sql, (rs, row) -> new LeaderboardResponse(rs.getInt("rank_number"),
                rs.getString("full_name"), rs.getString("username"), rs.getInt("score"),
                rs.getInt("activity_count")), args.toArray());
    }

    public List<Map<String, Object>> analytics(long projectId, long viewerId) {
        Map<String, Object> row = jdbc.queryForMap("""
                SELECT COUNT(*) AS activity_count,
                       COUNT(DISTINCT user_id) AS contributor_count,
                       COALESCE(SUM(activity_type = 'ISSUE_CREATED'), 0) AS issues_created,
                       COALESCE(SUM(activity_type = 'ISSUE_RESOLVED'), 0) AS issues_resolved
                FROM contribution_activities WHERE project_id = ?
                """, projectId);
        String mostActive = jdbc.query("""
                SELECT CASE WHEN u.profile_visibility = 'PUBLIC' OR u.id = ?
                            THEN u.username ELSE 'Private contributor' END
                FROM contribution_activities a
                JOIN users u ON u.id = a.user_id
                WHERE a.project_id = ?
                GROUP BY a.user_id, u.id, u.username, u.profile_visibility
                ORDER BY COUNT(*) DESC, u.username LIMIT 1
                """, rs -> rs.next() ? rs.getString(1) : "", viewerId, projectId);
        row.put("most_active_member", mostActive);
        return List.of(row);
    }

    private LocalDateTime localDateTime(Timestamp value) {
        return value == null ? null : value.toLocalDateTime();
    }
}
