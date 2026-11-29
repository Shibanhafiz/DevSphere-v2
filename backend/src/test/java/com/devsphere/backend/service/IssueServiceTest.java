package com.devsphere.backend.service;

import com.devsphere.backend.config.DatabaseAccessGuard;
import com.devsphere.backend.domain.IssuePriority;
import com.devsphere.backend.domain.IssueStatus;
import com.devsphere.backend.domain.IssueType;
import com.devsphere.backend.dto.ApiDtos.IssuePatchRequest;
import com.devsphere.backend.entity.IssueRecord;
import com.devsphere.backend.exception.ApiException;
import com.devsphere.backend.repository.IssueRepository;
import com.devsphere.backend.repository.ProjectRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IssueServiceTest {
    private final IssueRepository issues = mock(IssueRepository.class);
    private final ProjectRepository projects = mock(ProjectRepository.class);
    private final ContributionService contributions = mock(ContributionService.class);
    private final IssueService service = new IssueService(issues, projects, contributions,
            mock(DatabaseAccessGuard.class));

    @Test
    void rejectsInvalidStatusTransitionWithoutUpdatingIssue() {
        IssueRecord issue = new IssueRecord(4, 9, "Project", "Issue", null, IssueType.BUG,
                IssuePriority.MEDIUM, IssueStatus.OPEN, 3, "reporter", null, null,
                null, LocalDateTime.now(), LocalDateTime.now());
        when(issues.findById(3, 4)).thenReturn(Optional.of(issue));

        ApiException error = assertThrows(ApiException.class,
                () -> service.update(4, new IssuePatchRequest(null, null, null, null, null,
                        IssueStatus.CLOSED, null, null, null, null), 3));

        assertEquals(400, error.status().value());
        verify(issues, never()).update(anyLong(), anyLong(), any(), any(), any(), any(), any(), any(), any(), any());
        verify(contributions, never()).issueStatusChanged(anyLong(), anyLong(), anyLong(), any());
    }
}
