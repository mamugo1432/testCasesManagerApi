package es.test.manager.application.dto.statistics;

import java.math.BigDecimal;

/**
 * One row of the priority distribution. The priority is serialized in uppercase and always includes
 * {@code HIGH}, {@code MEDIUM} and {@code LOW} (RF-013 a RF-018, RF-033).
 */
public record PriorityDistributionResponse(String priority, long testCaseCount, BigDecimal percentage) {}
