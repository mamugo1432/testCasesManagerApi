package es.test.manager.domain.model;

/** Number of test cases of one project grouped by priority (RF-013 a RF-017). */
public record PriorityCount(Priority priority, long count) {}
