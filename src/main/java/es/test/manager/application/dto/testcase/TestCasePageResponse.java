package es.test.manager.application.dto.testcase;

import java.util.List;

/**
 * Paged listing wrapper with the requested page number and page size (RF-021 a RF-026).
 */
public record TestCasePageResponse(
        List<TestCaseSummaryResponse> testCases, int page, int size, long totalElements, int totalPages) {}
