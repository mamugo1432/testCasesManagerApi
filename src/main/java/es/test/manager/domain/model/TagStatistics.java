package es.test.manager.domain.model;

import java.math.BigDecimal;

/**
 * One row of the tag distribution. {@code tagId} is the global tag identifier, {@code name} the
 * persisted visible name and the two percentages use different denominators: project test cases
 * and total tag assignments (RF-019 a RF-029).
 */
public record TagStatistics(
        Long tagId,
        String name,
        long testCaseCount,
        BigDecimal testCasePercentage,
        BigDecimal tagAssignmentPercentage) {}
