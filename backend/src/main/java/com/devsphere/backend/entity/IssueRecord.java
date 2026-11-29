package com.devsphere.backend.entity;

import com.devsphere.backend.domain.IssuePriority;
import com.devsphere.backend.domain.IssueStatus;
import com.devsphere.backend.domain.IssueType;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record IssueRecord(
        long id,
        long projectId,
        String projectName,
        String title,
        String description,
        IssueType issueType,
        IssuePriority priority,
        IssueStatus status,
        long reporterId,
        String reporterUsername,
        Long assigneeId,
        String assigneeUsername,
        LocalDate dueDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
