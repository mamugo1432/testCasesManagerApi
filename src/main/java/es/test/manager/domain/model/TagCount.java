package es.test.manager.domain.model;

/** Number of project test cases that use one global tag (RF-019 a RF-023). */
public record TagCount(Long tagId, String name, long count) {}
