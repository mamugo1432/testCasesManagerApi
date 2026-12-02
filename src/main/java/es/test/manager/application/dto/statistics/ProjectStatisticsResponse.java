package es.test.manager.application.dto.statistics;

import java.math.BigDecimal;
import java.util.List;

/**
 * Statistics of one project returned by {@code GET /api/projects/{projectId}/statistics}. It never
 * exposes {@code userId} or data from other projects; empty lists are serialized as {@code []}
 * (RF-006 a RF-012, RF-021, RF-033).
 */
public record ProjectStatisticsResponse(
        long totalTestCases,
        long completedTestCases,
        long pendingTestCases,
        BigDecimal completedPercentage,
        BigDecimal pendingPercentage,
        List<PriorityDistributionResponse> priorityDistribution,
        long totalTagAssignments,
        List<TagDistributionResponse> tagDistribution) {}
