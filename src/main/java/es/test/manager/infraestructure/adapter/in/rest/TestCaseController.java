package es.test.manager.infraestructure.adapter.in.rest;

import es.test.manager.application.dto.testcase.CreateTestCaseRequest;
import es.test.manager.application.dto.testcase.TestCaseDetailResponse;
import es.test.manager.domain.port.in.CreateTestCaseUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Test case endpoints nested under a project; ownership is resolved by the use cases. */
@RestController
@RequestMapping("/api/projects/{projectId}/test-cases")
@RequiredArgsConstructor
public class TestCaseController {

    private final CreateTestCaseUseCase createTestCaseUseCase;

    @PostMapping
    public ResponseEntity<TestCaseDetailResponse> create(
            @PathVariable Long projectId, @Valid @RequestBody CreateTestCaseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(createTestCaseUseCase.create(projectId, request));
    }
}
