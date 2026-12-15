package es.test.manager.domain.port.in;

import es.test.manager.application.dto.testcase.AddTagRequest;
import es.test.manager.application.dto.testcase.TestCaseDetailResponse;

/** Inbound port: associate one tag with a test case owned by the authenticated user (RF-058 a RF-065). */
public interface AddTestCaseTagUseCase {

    TestCaseDetailResponse addTag(Long projectId, Long testCaseId, AddTagRequest request);
}
