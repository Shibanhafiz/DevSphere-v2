package com.devsphere.backend.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.devsphere.backend.dto.ApiDtos.ErrorResponse;
import com.devsphere.backend.dto.ApiDtos.PageResponse;
import com.devsphere.backend.util.PageRequest;

class ApiResponseStructureTest {

    @Test
    void errorResponseContainsStandardFields() {
        ErrorResponse response = new ErrorResponse(
                Instant.parse("2026-01-01T00:00:00Z"), 400, "Bad Request", "Invalid", "/api/test", Map.of("field", "msg"));

        assertThat(response.timestamp()).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"));
        assertThat(response.status()).isEqualTo(400);
        assertThat(response.error()).isEqualTo("Bad Request");
        assertThat(response.message()).isEqualTo("Invalid");
        assertThat(response.path()).isEqualTo("/api/test");
        assertThat(response.fieldErrors()).containsEntry("field", "msg");
    }

    @Test
    void pageResponseComputesTotalPages() {
        PageResponse<String> page = PageResponse.of(java.util.List.of("a", "b"), new PageRequest(0, 2), 5);
        assertThat(page.totalElements()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(page.page()).isEqualTo(0);
        assertThat(page.size()).isEqualTo(2);
    }
}
