package es.test.manager.domain.port.in;

import es.test.manager.application.dto.testcase.TestCaseDetailResponse;
import es.test.manager.application.dto.testcase.UpdateTestCaseStatusRequest;

/** Inbound port: change the status of a test case owned by the authenticated user (RF-035 a RF-070). */
public interface UpdateTestCaseStatusUseCase {

    TestCaseDetailResponse updateStatus(Long projectId, Long testCaseId, UpdateTestCaseStatusRequest request);
}
