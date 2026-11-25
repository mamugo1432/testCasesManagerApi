package es.test.manager.application.service;

import es.test.manager.application.dto.testcase.CreateTestCaseRequest;
import es.test.manager.application.dto.testcase.StepRequest;
import es.test.manager.application.dto.testcase.TestCaseDetailResponse;
import es.test.manager.application.dto.testcase.TestCasePageResponse;
import es.test.manager.application.dto.testcase.TestCaseSummaryResponse;
import es.test.manager.application.dto.testcase.UpdateTestCaseRequest;
import es.test.manager.application.mapper.TestCaseDtoMapper;
import es.test.manager.domain.exception.InvalidPageException;
import es.test.manager.domain.exception.InvalidTestCaseStateException;
import es.test.manager.domain.exception.ProjectNotFoundException;
import es.test.manager.domain.exception.TestCaseNotFoundException;
import es.test.manager.domain.model.AuthenticatedUser;
import es.test.manager.domain.model.PageResult;
import es.test.manager.domain.model.Priority;
import es.test.manager.domain.model.Status;
import es.test.manager.domain.model.Tag;
import es.test.manager.domain.model.TestCase;
import es.test.manager.domain.model.TestStep;
import es.test.manager.domain.port.in.CreateTestCaseUseCase;
import es.test.manager.domain.port.in.DeleteTestCaseUseCase;
import es.test.manager.domain.port.in.GetTestCaseUseCase;
import es.test.manager.domain.port.in.ListTestCasesUseCase;
import es.test.manager.domain.port.in.UpdateTestCaseUseCase;
import es.test.manager.domain.port.out.CurrentUserProvider;
import es.test.manager.domain.port.out.ProjectRepository;
import es.test.manager.domain.port.out.TestCaseRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Application service implementing the test case use cases (RF-001 a RF-084). */
@Service
@RequiredArgsConstructor
public class TestCaseService
        implements CreateTestCaseUseCase,
                ListTestCasesUseCase,
                GetTestCaseUseCase,
                UpdateTestCaseUseCase,
                DeleteTestCaseUseCase {

    /** Fixed page size of the listing (RF-021, RF-025). */
    public static final int PAGE_SIZE = 15;

    private final TestCaseRepository testCaseRepository;
    private final ProjectRepository projectRepository;
    private final TagResolver tagResolver;
    private final CurrentUserProvider currentUserProvider;
    private final TestCaseDtoMapper testCaseDtoMapper;

    /**
     * RF-002, RF-003, RF-007 a RF-020. Tags are validated and resolved before the project lookup, so
     * an invalid tag answers 400 even for a foreign project; the transaction rolls back any tag
     * created before a later failure. The server assigns {@code IN_PROGRESS}, the creation date,
     * the step positions and the project, and blanks in optional texts become {@code null}.
     */
    @Override
    @Transactional
    public TestCaseDetailResponse create(Long projectId, CreateTestCaseRequest request) {
        List<Tag> tags = tagResolver.resolve(request.tags() == null ? List.of() : request.tags());

        AuthenticatedUser user = currentUserProvider.getCurrentUser();
        projectRepository.findByIdAndUserId(projectId, user.getId()).orElseThrow(ProjectNotFoundException::new);

        TestCase testCase = TestCase.builder()
                .projectId(projectId)
                .title(request.title())
                .description(normalizeOptional(request.description()))
                .expectedResult(normalizeOptional(request.expectedResult()))
                .priority(Priority.valueOf(request.priority()))
                .status(Status.IN_PROGRESS)
                .createdAt(LocalDateTime.now())
                .steps(toSteps(request.steps()))
                .tags(tags)
                .build();

        return toDetailResponse(testCaseRepository.save(testCase));
    }

    /**
     * RF-021 a RF-027. A negative page is rejected before the project lookup, a foreign project
     * answers the same 404 as a missing one, and the wrapper keeps the requested page and the fixed
     * size while preserving the totals of an empty page beyond the last one.
     */
    @Override
    public TestCasePageResponse list(Long projectId, int page) {
        if (page < 0) {
            throw new InvalidPageException();
        }

        AuthenticatedUser user = currentUserProvider.getCurrentUser();
        projectRepository.findByIdAndUserId(projectId, user.getId()).orElseThrow(ProjectNotFoundException::new);

        PageResult<TestCase> pageResult = testCaseRepository.findPageByProjectId(projectId, page, PAGE_SIZE);
        List<TestCaseSummaryResponse> testCases = pageResult.getContent().stream()
                .map(testCase -> testCaseDtoMapper.toSummary(withOrderedChildren(testCase)))
                .toList();

        return new TestCasePageResponse(
                testCases, page, PAGE_SIZE, pageResult.getTotalElements(), pageResult.getTotalPages());
    }

    /**
     * RF-028 a RF-031. The project is resolved by owner and the test case by id and project, so a
     * foreign test case or one from another project answers the same 404 as a missing one.
     */
    @Override
    public TestCaseDetailResponse get(Long projectId, Long testCaseId) {
        AuthenticatedUser user = currentUserProvider.getCurrentUser();
        projectRepository.findByIdAndUserId(projectId, user.getId()).orElseThrow(ProjectNotFoundException::new);

        return testCaseRepository
                .findByIdAndProjectId(testCaseId, projectId)
                .map(this::toDetailResponse)
                .orElseThrow(TestCaseNotFoundException::new);
    }

    /**
     * RF-032 a RF-044, RF-049 a RF-053. Full replacement: the COMPLETED rule is defended before any
     * persistence, tags are validated and resolved before the project lookup, and only the editable
     * fields change; {@code id}, {@code projectId} and {@code createdAt} come from the stored test
     * case. Omitted optionals are cleared and step positions are reassigned from 1.
     */
    @Override
    @Transactional
    public TestCaseDetailResponse update(Long projectId, Long testCaseId, UpdateTestCaseRequest request) {
        Status status = Status.valueOf(request.status());
        String expectedResult = normalizeOptional(request.expectedResult());
        if (status == Status.COMPLETED && expectedResult == null) {
            throw new InvalidTestCaseStateException();
        }

        List<Tag> tags = tagResolver.resolve(request.tags() == null ? List.of() : request.tags());

        AuthenticatedUser user = currentUserProvider.getCurrentUser();
        projectRepository.findByIdAndUserId(projectId, user.getId()).orElseThrow(ProjectNotFoundException::new);

        TestCase existing = testCaseRepository
                .findByIdAndProjectId(testCaseId, projectId)
                .orElseThrow(TestCaseNotFoundException::new);

        TestCase updated = TestCase.builder()
                .id(existing.getId())
                .projectId(existing.getProjectId())
                .createdAt(existing.getCreatedAt())
                .title(request.title())
                .description(normalizeOptional(request.description()))
                .expectedResult(expectedResult)
                .priority(Priority.valueOf(request.priority()))
                .status(status)
                .steps(toSteps(request.steps()))
                .tags(tags)
                .build();

        return toDetailResponse(testCaseRepository.replaceChildren(updated));
    }

    /**
     * RF-045 a RF-048, RF-056. Only the test case row is deleted; MySQL removes its steps and tag
     * associations through the foreign-key cascades and the global tags remain. A second deletion
     * answers 404 because the test case can no longer be resolved.
     */
    @Override
    @Transactional
    public void delete(Long projectId, Long testCaseId) {
        AuthenticatedUser user = currentUserProvider.getCurrentUser();
        projectRepository.findByIdAndUserId(projectId, user.getId()).orElseThrow(ProjectNotFoundException::new);

        TestCase testCase = testCaseRepository
                .findByIdAndProjectId(testCaseId, projectId)
                .orElseThrow(TestCaseNotFoundException::new);
        testCaseRepository.deleteById(testCase.getId());
    }

    private static String normalizeOptional(String value) {
        return value == null || value.trim().isEmpty() ? null : value;
    }

    private static List<TestStep> toSteps(List<StepRequest> steps) {
        List<TestStep> result = new ArrayList<>(steps.size());
        for (int index = 0; index < steps.size(); index++) {
            result.add(TestStep.builder()
                    .instruction(steps.get(index).instruction())
                    .position(index + 1)
                    .build());
        }
        return List.copyOf(result);
    }

    private TestCaseDetailResponse toDetailResponse(TestCase testCase) {
        return testCaseDtoMapper.toDetail(withOrderedChildren(testCase));
    }

    private static TestCase withOrderedChildren(TestCase testCase) {
        List<TestStep> steps = testCase.getSteps() == null
                ? List.of()
                : testCase.getSteps().stream()
                        .sorted(Comparator.comparing(TestStep::getPosition))
                        .toList();
        List<Tag> tags = testCase.getTags() == null
                ? List.of()
                : testCase.getTags().stream()
                        .sorted(Comparator.comparing(Tag::getName))
                        .toList();
        return TestCase.builder()
                .id(testCase.getId())
                .projectId(testCase.getProjectId())
                .title(testCase.getTitle())
                .description(testCase.getDescription())
                .expectedResult(testCase.getExpectedResult())
                .priority(testCase.getPriority())
                .status(testCase.getStatus())
                .createdAt(testCase.getCreatedAt())
                .steps(steps)
                .tags(tags)
                .build();
    }
}
