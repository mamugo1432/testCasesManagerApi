package es.test.manager.infraestructure.adapter.out.persistence;

/** Number of project test cases that use one global tag (RF-019 a RF-023). */
public record TagCountRow(Long tagId, String name, Long count) {}
