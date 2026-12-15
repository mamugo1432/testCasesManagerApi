package es.test.manager.domain.port.in;

/** Inbound port: remove one tag association from a test case owned by the authenticated user (RF-065). */
public interface RemoveTestCaseTagUseCase {

    void removeTag(Long projectId, Long testCaseId, Long tagId);
}
