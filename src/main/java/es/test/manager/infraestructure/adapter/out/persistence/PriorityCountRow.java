package es.test.manager.infraestructure.adapter.out.persistence;

import es.test.manager.domain.model.Priority;

/** Number of test cases of one project grouped by priority (RF-013 a RF-017). */
public record PriorityCountRow(Priority priority, Long count) {}
