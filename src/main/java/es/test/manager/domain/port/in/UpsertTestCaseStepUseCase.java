package es.test.manager.domain.port.in;

import es.test.manager.application.dto.testcase.TestCaseDetailResponse;
import es.test.manager.application.dto.testcase.UpsertStepRequest;

/** Inbound port: add or modify one step of a test case owned by the authenticated user (RF-049 a RF-053). */
public interface UpsertTestCaseStepUseCase {

    TestCaseDetailResponse upsertStep(Long projectId, Long testCaseId, int position, UpsertStepRequest request);
}
