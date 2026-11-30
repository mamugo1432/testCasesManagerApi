package es.test.manager.domain.model;

import java.util.List;

/**
 * Raw aggregates of one project, as delivered by the persistence port. It contains no percentages
 * or derived values: the domain calculator applies the business formulas (RF-007 a RF-023).
 */
public record ProjectStatisticsData(
        long totalTestCases,
        long completedTestCases,
        List<PriorityCount> priorityCounts,
        List<TagCount> tagCounts) {}
