package es.test.manager.application.dto.statistics;

import java.math.BigDecimal;

/**
 * One row of the tag distribution. {@code id} is the global tag identifier and {@code name} the
 * persisted visible name; {@code normalizedName} is never exposed (RF-019 a RF-029, RF-033).
 */
public record TagDistributionResponse(
        Long id,
        String name,
        long testCaseCount,
        BigDecimal testCasePercentage,
        BigDecimal tagAssignmentPercentage) {}
