package es.test.manager.infraestructure.adapter.out.persistence;

/** One tag of one test case, loaded in batch for a page of the listing (RF-026, RF-063). */
public record TestCaseTagRow(Long testCaseId, Long tagId, String name) {}
