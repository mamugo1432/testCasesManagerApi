package es.test.manager.domain.model;

import java.math.BigDecimal;

/**
 * One row of the priority distribution. It is a read-only result: the count and percentage are
 * calculated from the project test cases and never persisted (RF-013 a RF-018).
 */
public record PriorityStatistics(Priority priority, long testCaseCount, BigDecimal percentage) {}
