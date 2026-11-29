package com.devsphere.backend.repository;

import com.devsphere.backend.entity.ProjectFileRecord;
import com.devsphere.backend.dto.ApiDtos.ProjectFileResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
public class ProjectFileRepository {
    private static final String SELECT = """
            SELECT f.id, f.project_id, f.original_name, f.stored_name, f.relative_path, f.file_size,
                   f.file_extension, f.description, f.uploaded_by, u.username AS uploader_username, f.uploaded_at
            FROM project_files f JOIN users u ON u.id = f.uploaded_by
            """;

    private final JdbcTemplate jdbc;

    public ProjectFileRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<ProjectFileRecord> list(long projectId, int limit, int offset) {
        return jdbc.query(SELECT + " WHERE f.project_id = ? ORDER BY f.uploaded_at DESC, f.original_name LIMIT ? OFFSET ?",
                (rs, row) -> map(rs.getLong("id"), rs.getLong("project_id"), rs.getString("original_name"),
                        rs.getString("stored_name"), rs.getString("relative_path"), rs.getLong("file_size"),
                        rs.getString("file_extension"), rs.getString("description"), rs.getLong("uploaded_by"),
                        rs.getString("uploader_username"), rs.getTimestamp("uploaded_at")),
                projectId, limit, offset);
    }

    public long count(long projectId) {
        Long result = jdbc.queryForObject("SELECT COUNT(*) FROM project_files WHERE project_id = ?", Long.class, projectId);
        return result == null ? 0 : result;
    }

    public Optional<ProjectFileRecord> find(long id, long projectId) {
        return jdbc.query(SELECT + " WHERE f.id = ? AND f.project_id = ?",
                (rs, row) -> map(rs.getLong("id"), rs.getLong("project_id"), rs.getString("original_name"),
                        rs.getString("stored_name"), rs.getString("relative_path"), rs.getLong("file_size"),
                        rs.getString("file_extension"), rs.getString("description"), rs.getLong("uploaded_by"),
                        rs.getString("uploader_username"), rs.getTimestamp("uploaded_at")), id, projectId)
                .stream().findFirst();
    }

    public long insert(long projectId, String originalName, String storedName, String relativePath, long size,
                       String extension, String description, long uploadedBy) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO project_files
                    (project_id, original_name, stored_name, relative_path, file_size, file_extension, description, uploaded_by)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, projectId);
            statement.setString(2, originalName);
            statement.setString(3, storedName);
            statement.setString(4, relativePath);
            statement.setLong(5, size);
            statement.setString(6, extension.isBlank() ? null : extension);
            statement.setString(7, blankToNull(description));
            statement.setLong(8, uploadedBy);
            return statement;
        }, keys);
        Number key = keys.getKey();
        if (key == null) throw new IllegalStateException("The database did not return a file identifier.");
        return key.longValue();
    }

    public void updateMetadata(long id, long projectId, String name, String extension, String description) {
        int updated = jdbc.update("""
                UPDATE project_files SET original_name = ?, file_extension = ?, description = ?
                WHERE id = ? AND project_id = ?
                """, name, extension.isBlank() ? null : extension, blankToNull(description), id, projectId);
        if (updated == 0) throw new IllegalArgumentException("Project file was not found.");
    }

    public void updateContentMetadata(long id, long projectId, String name, long size, String extension) {
        int updated = jdbc.update("""
                UPDATE project_files SET original_name = ?, file_size = ?, file_extension = ?
                WHERE id = ? AND project_id = ?
                """, name, size, extension.isBlank() ? null : extension, id, projectId);
        if (updated == 0) throw new IllegalArgumentException("Project file was not found.");
    }

    public boolean delete(long id, long projectId) {
        return jdbc.update("DELETE FROM project_files WHERE id = ? AND project_id = ?", id, projectId) > 0;
    }

    public boolean isOwnerOrUploader(ProjectFileRecord file, long userId, long ownerId) {
        return file.uploadedBy() == userId || ownerId == userId;
    }

    private ProjectFileRecord map(long id, long projectId, String name, String storedName, String relativePath,
                                  long size, String extension, String description, long uploadedBy,
                                  String uploaderUsername, Timestamp uploadedAt) {
        return new ProjectFileRecord(id, projectId, name, storedName, relativePath, size, extension, description,
                uploadedBy, uploaderUsername, uploadedAt == null ? null : uploadedAt.toLocalDateTime());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
