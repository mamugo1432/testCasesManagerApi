package es.test.manager.domain.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * Calculated statistics of one project. It is a read-only result assembled on every request and
 * never stored in the database (RF-006 a RF-029).
 */
public record ProjectStatistics(
        long totalTestCases,
        long completedTestCases,
        long pendingTestCases,
        BigDecimal completedPercentage,
        BigDecimal pendingPercentage,
        List<PriorityStatistics> priorityDistribution,
        long totalTagAssignments,
        List<TagStatistics> tagDistribution) {}
