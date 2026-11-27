package es.test.manager.infraestructure.adapter.in.rest;

import es.test.manager.application.dto.testcase.CreateTestCaseRequest;
import es.test.manager.application.dto.testcase.TestCaseDetailResponse;
import es.test.manager.application.dto.testcase.TestCasePageResponse;
import es.test.manager.application.dto.testcase.UpdateTestCaseRequest;
import es.test.manager.domain.port.in.CreateTestCaseUseCase;
import es.test.manager.domain.port.in.DeleteTestCaseUseCase;
import es.test.manager.domain.port.in.GetTestCaseUseCase;
import es.test.manager.domain.port.in.ListTestCasesUseCase;
import es.test.manager.domain.port.in.UpdateTestCaseUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Test case endpoints nested under a project; ownership is resolved by the use cases. */
@RestController
@RequestMapping("/api/projects/{projectId}/test-cases")
@RequiredArgsConstructor
public class TestCaseController {

    private final CreateTestCaseUseCase createTestCaseUseCase;
    private final ListTestCasesUseCase listTestCasesUseCase;
    private final GetTestCaseUseCase getTestCaseUseCase;
    private final UpdateTestCaseUseCase updateTestCaseUseCase;
    private final DeleteTestCaseUseCase deleteTestCaseUseCase;

    @PostMapping
    public ResponseEntity<TestCaseDetailResponse> create(
            @PathVariable Long projectId, @Valid @RequestBody CreateTestCaseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(createTestCaseUseCase.create(projectId, request));
    }

    @GetMapping
    public ResponseEntity<TestCasePageResponse> list(
            @PathVariable Long projectId, @RequestParam(defaultValue = "0") int page) {
        return ResponseEntity.ok(listTestCasesUseCase.list(projectId, page));
    }

    @GetMapping("/{testCaseId}")
    public ResponseEntity<TestCaseDetailResponse> get(@PathVariable Long projectId, @PathVariable Long testCaseId) {
        return ResponseEntity.ok(getTestCaseUseCase.get(projectId, testCaseId));
    }

    @PutMapping("/{testCaseId}")
    public ResponseEntity<TestCaseDetailResponse> update(
            @PathVariable Long projectId,
            @PathVariable Long testCaseId,
            @Valid @RequestBody UpdateTestCaseRequest request) {
        return ResponseEntity.ok(updateTestCaseUseCase.update(projectId, testCaseId, request));
    }

    @DeleteMapping("/{testCaseId}")
    public ResponseEntity<Void> delete(@PathVariable Long projectId, @PathVariable Long testCaseId) {
        deleteTestCaseUseCase.delete(projectId, testCaseId);
        return ResponseEntity.noContent().build();
    }
}
