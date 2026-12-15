package es.test.manager.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import es.test.manager.application.dto.testcase.AddTagRequest;
import es.test.manager.application.dto.testcase.CreateTestCaseRequest;
import es.test.manager.application.dto.testcase.StepRequest;
import es.test.manager.application.dto.testcase.TestCaseDetailResponse;
import es.test.manager.application.dto.testcase.TestCasePageResponse;
import es.test.manager.application.dto.testcase.TestCaseSummaryResponse;
import es.test.manager.application.dto.testcase.UpdateTestCaseRequest;
import es.test.manager.application.dto.testcase.UpdateTestCaseStatusRequest;
import es.test.manager.application.dto.testcase.UpsertStepRequest;
import es.test.manager.application.mapper.TestCaseDtoMapper;
import es.test.manager.domain.exception.InvalidPageException;
import es.test.manager.domain.exception.InvalidPageSizeException;
import es.test.manager.domain.exception.InvalidStepPositionException;
import es.test.manager.domain.exception.InvalidTagNameException;
import es.test.manager.domain.exception.InvalidTestCaseStateException;
import es.test.manager.domain.exception.ProjectNotFoundException;
import es.test.manager.domain.exception.TagConflictException;
import es.test.manager.domain.exception.TagNotFoundException;
import es.test.manager.domain.exception.TestCaseNotFoundException;
import es.test.manager.domain.model.AuthenticatedUser;
import es.test.manager.domain.model.PageResult;
import es.test.manager.domain.model.Priority;
import es.test.manager.domain.model.Project;
import es.test.manager.domain.model.Role;
import es.test.manager.domain.model.Status;
import es.test.manager.domain.model.Tag;
import es.test.manager.domain.model.TestCase;
import es.test.manager.domain.model.TestStep;
import es.test.manager.domain.port.out.CurrentUserProvider;
import es.test.manager.domain.port.out.ProjectRepository;
import es.test.manager.domain.port.out.TestCaseRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Creation behavior of the test case application service (RF-001 a RF-020, RF-049, RF-058 a RF-062). */
@ExtendWith(MockitoExtension.class)
class TestCaseServiceTest {

    private static final AuthenticatedUser USER = new AuthenticatedUser(7L, "ana", "ana@example.com", Role.USER);
    private static final Long PROJECT_ID = 3L;

    @Mock
    private TestCaseRepository testCaseRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private TagResolver tagResolver;

    @Mock
    private CurrentUserProvider currentUserProvider;

    private TestCaseService testCaseService;

    @BeforeEach
    void setUp() {
        testCaseService = new TestCaseService(
                testCaseRepository,
                projectRepository,
                tagResolver,
                currentUserProvider,
                Mappers.getMapper(TestCaseDtoMapper.class));
    }

    private static Project project() {
        return Project.builder()
                .id(PROJECT_ID)
                .userId(7L)
                .title("Proyecto")
                .createdAt(LocalDateTime.of(2026, 11, 1, 9, 0))
                .build();
    }

    private static Tag tag(long id, String name, String normalizedName) {
        return Tag.builder().id(id).name(name).normalizedName(normalizedName).build();
    }

    private static CreateTestCaseRequest request(String description, String expectedResult, List<String> tags) {
        return new CreateTestCaseRequest(
                "Login válido",
                description,
                expectedResult,
                "HIGH",
                List.of(new StepRequest("Abrir login"), new StepRequest("Pulsar Entrar")),
                tags);
    }

    private void allowProject() {
        given(currentUserProvider.getCurrentUser()).willReturn(USER);
        given(projectRepository.findByIdAndUserId(PROJECT_ID, 7L)).willReturn(Optional.of(project()));
    }

    private void allowSave() {
        given(testCaseRepository.save(any(TestCase.class))).willAnswer(invocation -> {
            TestCase testCase = invocation.getArgument(0);
            testCase.setId(12L);
            return testCase;
        });
    }

    @Test
    void createResolvesTheOwnerAndTheProjectByOwner() {
        allowProject();
        allowSave();
        given(tagResolver.resolve(any())).willReturn(List.of());

        testCaseService.create(PROJECT_ID, request(null, null, null));

        verify(currentUserProvider).getCurrentUser();
        verify(projectRepository).findByIdAndUserId(PROJECT_ID, 7L);
    }

    @Test
    void createResponds404WhenTheProjectDoesNotExistOrIsForeign() {
        given(currentUserProvider.getCurrentUser()).willReturn(USER);
        given(projectRepository.findByIdAndUserId(PROJECT_ID, 7L)).willReturn(Optional.empty());
        given(tagResolver.resolve(any())).willReturn(List.of());

        assertThatThrownBy(() -> testCaseService.create(PROJECT_ID, request(null, null, null)))
                .isInstanceOf(ProjectNotFoundException.class)
                .hasMessage("Proyecto no encontrado");

        verify(testCaseRepository, never()).save(any(TestCase.class));
    }

    @Test
    void createAlwaysStartsInProgressWithTheServerCreationDate() {
        allowProject();
        allowSave();
        given(tagResolver.resolve(any())).willReturn(List.of());
        LocalDateTime before = LocalDateTime.now();

        testCaseService.create(PROJECT_ID, request(null, null, null));

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository).save(captor.capture());
        TestCase saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(Status.IN_PROGRESS);
        assertThat(saved.getCreatedAt()).isAfterOrEqualTo(before);
        assertThat(saved.getCreatedAt()).isBeforeOrEqualTo(LocalDateTime.now());
        assertThat(saved.getProjectId()).isEqualTo(PROJECT_ID);
    }

    @Test
    void createKeepsTheTitleAndInstructionsExactlyAsReceived() {
        allowProject();
        allowSave();
        given(tagResolver.resolve(any())).willReturn(List.of());
        CreateTestCaseRequest request = new CreateTestCaseRequest(
                "  Título  con espacios  ",
                null,
                null,
                "MEDIUM",
                List.of(new StepRequest("  Abrir  login  "), new StepRequest("Pulsar\nEntrar")),
                null);

        testCaseService.create(PROJECT_ID, request);

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository).save(captor.capture());
        TestCase saved = captor.getValue();
        assertThat(saved.getTitle()).isEqualTo("  Título  con espacios  ");
        assertThat(saved.getSteps())
                .extracting(TestStep::getInstruction)
                .containsExactly("  Abrir  login  ", "Pulsar\nEntrar");
        assertThat(saved.getPriority()).isEqualTo(Priority.MEDIUM);
    }

    @Test
    void createStoresBlankOptionalTextsAsNull() {
        allowProject();
        allowSave();
        given(tagResolver.resolve(any())).willReturn(List.of());

        testCaseService.create(PROJECT_ID, request("", "   \t\n", null));

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository).save(captor.capture());
        assertThat(captor.getValue().getDescription()).isNull();
        assertThat(captor.getValue().getExpectedResult()).isNull();
    }

    @Test
    void createStoresNonBlankOptionalTextsExactlyAsReceived() {
        allowProject();
        allowSave();
        given(tagResolver.resolve(any())).willReturn(List.of());

        testCaseService.create(PROJECT_ID, request("  Descripción  ", "  Resultado  ", null));

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository).save(captor.capture());
        assertThat(captor.getValue().getDescription()).isEqualTo("  Descripción  ");
        assertThat(captor.getValue().getExpectedResult()).isEqualTo("  Resultado  ");
    }

    @Test
    void createNumbersTheStepsFromOneWithoutGaps() {
        allowProject();
        allowSave();
        given(tagResolver.resolve(any())).willReturn(List.of());
        CreateTestCaseRequest request = new CreateTestCaseRequest(
                "Título",
                null,
                null,
                "LOW",
                List.of(new StepRequest("Uno"), new StepRequest("Dos"), new StepRequest("Tres")),
                null);

        testCaseService.create(PROJECT_ID, request);

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository).save(captor.capture());
        assertThat(captor.getValue().getSteps())
                .extracting(TestStep::getPosition)
                .containsExactly(1, 2, 3);
        assertThat(captor.getValue().getSteps())
                .extracting(TestStep::getInstruction)
                .containsExactly("Uno", "Dos", "Tres");
    }

    @Test
    void createAttachesTheTagsResolvedByTheTagResolver() {
        allowProject();
        allowSave();
        Tag functional = tag(1L, "Funcional", "funcional");
        given(tagResolver.resolve(List.of("Funcional", "funcional"))).willReturn(List.of(functional));

        TestCaseDetailResponse response =
                testCaseService.create(PROJECT_ID, request(null, null, List.of("Funcional", "funcional")));

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository).save(captor.capture());
        assertThat(captor.getValue().getTags()).containsExactly(functional);
        assertThat(response.tags())
                .extracting(tagResponse -> tagResponse.name())
                .containsExactly("Funcional");
    }

    @Test
    void createReturnsTheCompleteDetailOfTheSavedTestCase() {
        allowProject();
        allowSave();
        Tag tag = tag(1L, "Funcional", "funcional");
        given(tagResolver.resolve(any())).willReturn(List.of(tag));

        TestCaseDetailResponse response =
                testCaseService.create(PROJECT_ID, request("Descripción", "Resultado", List.of("Funcional")));

        assertThat(response.id()).isEqualTo(12L);
        assertThat(response.projectId()).isEqualTo(PROJECT_ID);
        assertThat(response.title()).isEqualTo("Login válido");
        assertThat(response.description()).isEqualTo("Descripción");
        assertThat(response.expectedResult()).isEqualTo("Resultado");
        assertThat(response.priority()).isEqualTo("HIGH");
        assertThat(response.status()).isEqualTo("IN_PROGRESS");
        assertThat(response.steps())
                .extracting(step -> step.position() + ":" + step.instruction())
                .containsExactly("1:Abrir login", "2:Pulsar Entrar");
    }

    @Test
    void createRejectsAnInvalidTagBeforeConsultingTheProject() {
        given(tagResolver.resolve(any())).willThrow(new InvalidTagNameException(1, "La etiqueta no es válida"));

        assertThatThrownBy(() -> testCaseService.create(PROJECT_ID, request(null, null, List.of("ok", "   "))))
                .isInstanceOfSatisfying(InvalidTagNameException.class, exception -> assertThat(exception.getIndex())
                        .isEqualTo(1));

        verifyNoInteractions(projectRepository, testCaseRepository);
    }

    @Test
    void createDoesNotSaveTheTestCaseWhenATagConflicts() {
        given(tagResolver.resolve(any())).willThrow(new TagConflictException());

        assertThatThrownBy(() -> testCaseService.create(PROJECT_ID, request(null, null, List.of("Nueva"))))
                .isInstanceOf(TagConflictException.class);

        verify(testCaseRepository, never()).save(any(TestCase.class));
    }

    @Test
    void createAllowsRepeatedTitles() {
        allowProject();
        allowSave();
        given(tagResolver.resolve(any())).willReturn(List.of());

        testCaseService.create(PROJECT_ID, request(null, null, null));
        testCaseService.create(PROJECT_ID, request(null, null, null));

        verify(testCaseRepository, org.mockito.Mockito.times(2)).save(any(TestCase.class));
    }

    private static TestCase testCase(long id, String title, LocalDateTime createdAt, List<Tag> tags) {
        return TestCase.builder()
                .id(id)
                .projectId(PROJECT_ID)
                .title(title)
                .description("Descripción " + id)
                .expectedResult("Resultado " + id)
                .priority(Priority.HIGH)
                .status(Status.IN_PROGRESS)
                .createdAt(createdAt)
                .steps(List.of(TestStep.builder()
                        .id(id * 10)
                        .testCaseId(id)
                        .position(1)
                        .instruction("Paso " + id)
                        .build()))
                .tags(tags)
                .build();
    }

    private static PageResult<TestCase> page(List<TestCase> content, int page, long totalElements, int totalPages) {
        return PageResult.<TestCase>builder()
                .content(content)
                .page(page)
                .size(TestCaseService.DEFAULT_PAGE_SIZE)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .build();
    }

    @Test
    void listRejectsANegativePageBeforeConsultingTheProject() {
        assertThatThrownBy(() -> testCaseService.list(PROJECT_ID, -1, TestCaseService.DEFAULT_PAGE_SIZE))
                .isInstanceOf(InvalidPageException.class);

        verifyNoInteractions(projectRepository, testCaseRepository);
    }

    @Test
    void listRejectsAnInvalidSizeBeforeConsultingTheProject() {
        assertThatThrownBy(() -> testCaseService.list(PROJECT_ID, 0, 0)).isInstanceOf(InvalidPageSizeException.class);
        assertThatThrownBy(() -> testCaseService.list(PROJECT_ID, 0, TestCaseService.MAX_PAGE_SIZE + 1))
                .isInstanceOf(InvalidPageSizeException.class);

        verifyNoInteractions(projectRepository, testCaseRepository);
    }

    @Test
    void listResponds404WhenTheProjectDoesNotExistOrIsForeign() {
        given(currentUserProvider.getCurrentUser()).willReturn(USER);
        given(projectRepository.findByIdAndUserId(PROJECT_ID, 7L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> testCaseService.list(PROJECT_ID, 0, TestCaseService.DEFAULT_PAGE_SIZE))
                .isInstanceOf(ProjectNotFoundException.class)
                .hasMessage("Proyecto no encontrado");

        verifyNoInteractions(testCaseRepository);
    }

    @Test
    void listQueriesThePortWithTheRequestedPageAndSize() {
        allowProject();
        given(testCaseRepository.findPageByProjectId(PROJECT_ID, 2, 40)).willReturn(page(List.of(), 2, 0, 0));

        testCaseService.list(PROJECT_ID, 2, 40);

        verify(testCaseRepository).findPageByProjectId(PROJECT_ID, 2, 40);
    }

    @Test
    void listBuildsTheWrapperWithTheTotalsDeliveredByThePort() {
        allowProject();
        given(testCaseRepository.findPageByProjectId(PROJECT_ID, 0, TestCaseService.DEFAULT_PAGE_SIZE))
                .willReturn(page(
                        List.of(
                                testCase(12L, "Primero", LocalDateTime.of(2026, 11, 17, 10, 0), List.of()),
                                testCase(11L, "Segundo", LocalDateTime.of(2026, 11, 16, 10, 0), List.of())),
                        0,
                        16,
                        2));

        TestCasePageResponse response = testCaseService.list(PROJECT_ID, 0, TestCaseService.DEFAULT_PAGE_SIZE);

        assertThat(response.page()).isZero();
        assertThat(response.size()).isEqualTo(15);
        assertThat(response.totalElements()).isEqualTo(16);
        assertThat(response.totalPages()).isEqualTo(2);
        assertThat(response.testCases()).extracting(TestCaseSummaryResponse::id).containsExactly(12L, 11L);
    }

    @Test
    void listReturnsAnEmptyPageWithZeroTotalPages() {
        allowProject();
        given(testCaseRepository.findPageByProjectId(PROJECT_ID, 0, TestCaseService.DEFAULT_PAGE_SIZE))
                .willReturn(page(List.of(), 0, 0, 0));

        TestCasePageResponse response = testCaseService.list(PROJECT_ID, 0, TestCaseService.DEFAULT_PAGE_SIZE);

        assertThat(response.testCases()).isEmpty();
        assertThat(response.totalElements()).isZero();
        assertThat(response.totalPages()).isZero();
    }

    @Test
    void listKeepsTheRequestedPageAndTotalsWhenItIsBeyondTheLastPage() {
        allowProject();
        given(testCaseRepository.findPageByProjectId(PROJECT_ID, 9, TestCaseService.DEFAULT_PAGE_SIZE))
                .willReturn(page(List.of(), 9, 16, 2));

        TestCasePageResponse response = testCaseService.list(PROJECT_ID, 9, TestCaseService.DEFAULT_PAGE_SIZE);

        assertThat(response.testCases()).isEmpty();
        assertThat(response.page()).isEqualTo(9);
        assertThat(response.totalElements()).isEqualTo(16);
        assertThat(response.totalPages()).isEqualTo(2);
    }

    @Test
    void listReturnsSummariesWithoutExpectedResultOrSteps() {
        allowProject();
        given(testCaseRepository.findPageByProjectId(PROJECT_ID, 0, TestCaseService.DEFAULT_PAGE_SIZE))
                .willReturn(page(
                        List.of(testCase(12L, "Título", LocalDateTime.of(2026, 11, 17, 10, 0), List.of())), 0, 1, 1));

        TestCasePageResponse response = testCaseService.list(PROJECT_ID, 0, TestCaseService.DEFAULT_PAGE_SIZE);

        TestCaseSummaryResponse summary = response.testCases().getFirst();
        assertThat(summary.title()).isEqualTo("Título");
        assertThat(summary.priority()).isEqualTo("HIGH");
        assertThat(summary.status()).isEqualTo("IN_PROGRESS");
        assertThat(summary.createdAt()).isEqualTo("17/11/2026");
        assertThat(java.util.Arrays.stream(TestCaseSummaryResponse.class.getRecordComponents())
                        .map(component -> component.getName()))
                .doesNotContain("expectedResult", "steps");
    }

    @Test
    void listSortsTheTagsOfEachSummaryByName() {
        allowProject();
        given(testCaseRepository.findPageByProjectId(PROJECT_ID, 0, TestCaseService.DEFAULT_PAGE_SIZE))
                .willReturn(page(
                        List.of(testCase(
                                12L,
                                "Título",
                                LocalDateTime.of(2026, 11, 17, 10, 0),
                                List.of(tag(2L, "Zeta", "zeta"), tag(1L, "Alfa", "alfa"), tag(3L, "Beta", "beta")))),
                        0,
                        1,
                        1));

        TestCasePageResponse response = testCaseService.list(PROJECT_ID, 0, TestCaseService.DEFAULT_PAGE_SIZE);

        assertThat(response.testCases().getFirst().tags())
                .extracting(tag -> tag.name())
                .containsExactly("Alfa", "Beta", "Zeta");
    }

    @Test
    void getResponds404WhenTheProjectDoesNotExistOrIsForeign() {
        given(currentUserProvider.getCurrentUser()).willReturn(USER);
        given(projectRepository.findByIdAndUserId(PROJECT_ID, 7L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> testCaseService.get(PROJECT_ID, 12L))
                .isInstanceOf(ProjectNotFoundException.class)
                .hasMessage("Proyecto no encontrado");

        verifyNoInteractions(testCaseRepository);
    }

    @Test
    void getResponds404WhenTheTestCaseIsMissingForeignOrFromAnotherProject() {
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(99L, PROJECT_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> testCaseService.get(PROJECT_ID, 99L))
                .isInstanceOf(TestCaseNotFoundException.class)
                .hasMessage("Test case no encontrado");
    }

    @Test
    void getReturnsTheCompleteDetailOfTheTestCase() {
        allowProject();
        TestCase testCase = testCase(
                12L,
                "Login válido",
                LocalDateTime.of(2026, 11, 17, 10, 30),
                List.of(tag(1L, "Funcional", "funcional")));
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID)).willReturn(Optional.of(testCase));

        TestCaseDetailResponse response = testCaseService.get(PROJECT_ID, 12L);

        assertThat(response.id()).isEqualTo(12L);
        assertThat(response.projectId()).isEqualTo(PROJECT_ID);
        assertThat(response.title()).isEqualTo("Login válido");
        assertThat(response.description()).isEqualTo("Descripción 12");
        assertThat(response.expectedResult()).isEqualTo("Resultado 12");
        assertThat(response.priority()).isEqualTo("HIGH");
        assertThat(response.status()).isEqualTo("IN_PROGRESS");
        assertThat(response.createdAt()).isEqualTo("17/11/2026");
        assertThat(response.steps())
                .extracting(step -> step.position() + ":" + step.instruction())
                .containsExactly("1:Paso 12");
        assertThat(response.tags()).extracting(tag -> tag.name()).containsExactly("Funcional");
    }

    @Test
    void getSortsStepsByPositionAndTagsByName() {
        allowProject();
        TestCase testCase = TestCase.builder()
                .id(12L)
                .projectId(PROJECT_ID)
                .title("Título")
                .priority(Priority.HIGH)
                .status(Status.IN_PROGRESS)
                .createdAt(LocalDateTime.of(2026, 11, 17, 10, 30))
                .steps(List.of(
                        TestStep.builder().position(3).instruction("Tercero").build(),
                        TestStep.builder().position(1).instruction("Primero").build(),
                        TestStep.builder().position(2).instruction("Segundo").build()))
                .tags(List.of(tag(2L, "Zeta", "zeta"), tag(1L, "Alfa", "alfa")))
                .build();
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID)).willReturn(Optional.of(testCase));

        TestCaseDetailResponse response = testCaseService.get(PROJECT_ID, 12L);

        assertThat(response.steps())
                .extracting(step -> step.position() + ":" + step.instruction())
                .containsExactly("1:Primero", "2:Segundo", "3:Tercero");
        assertThat(response.tags()).extracting(tag -> tag.name()).containsExactly("Alfa", "Zeta");
    }

    @Test
    void getDoesNotExposeUserIdOrUpdatedAt() {
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID))
                .willReturn(Optional.of(testCase(12L, "Título", LocalDateTime.of(2026, 11, 17, 10, 30), List.of())));

        testCaseService.get(PROJECT_ID, 12L);

        assertThat(java.util.Arrays.stream(TestCaseDetailResponse.class.getRecordComponents())
                        .map(component -> component.getName()))
                .doesNotContain("userId", "updatedAt");
    }

    private static TestCase existingTestCase() {
        return TestCase.builder()
                .id(12L)
                .projectId(PROJECT_ID)
                .title("Título anterior")
                .description("Descripción anterior")
                .expectedResult("Resultado anterior")
                .priority(Priority.MEDIUM)
                .status(Status.IN_PROGRESS)
                .createdAt(LocalDateTime.of(2026, 11, 1, 9, 0))
                .steps(List.of(TestStep.builder()
                        .id(100L)
                        .testCaseId(12L)
                        .position(1)
                        .instruction("Paso anterior")
                        .build()))
                .tags(List.of(tag(1L, "Antigua", "antigua")))
                .build();
    }

    private static UpdateTestCaseRequest updateRequest(
            String description,
            String expectedResult,
            String priority,
            List<StepRequest> steps,
            List<String> tags,
            String status) {
        return new UpdateTestCaseRequest("Título nuevo", description, expectedResult, priority, steps, tags, status);
    }

    private void allowUpdate() {
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID)).willReturn(Optional.of(existingTestCase()));
        given(testCaseRepository.replaceChildren(any(TestCase.class)))
                .willAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void updateReplacesEveryEditableFieldAndKeepsIdProjectAndCreationDate() {
        allowUpdate();
        Tag newTag = tag(2L, "Nueva", "nueva");
        given(tagResolver.resolve(List.of("Nueva"))).willReturn(List.of(newTag));
        UpdateTestCaseRequest request = new UpdateTestCaseRequest(
                "Título nuevo",
                "Descripción nueva",
                "Resultado nuevo",
                "LOW",
                List.of(new StepRequest("Nuevo paso")),
                List.of("Nueva"),
                "COMPLETED");

        TestCaseDetailResponse response = testCaseService.update(PROJECT_ID, 12L, request);

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository).replaceChildren(captor.capture());
        TestCase saved = captor.getValue();
        assertThat(saved.getId()).isEqualTo(12L);
        assertThat(saved.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(saved.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 1, 9, 0));
        assertThat(saved.getTitle()).isEqualTo("Título nuevo");
        assertThat(saved.getDescription()).isEqualTo("Descripción nueva");
        assertThat(saved.getExpectedResult()).isEqualTo("Resultado nuevo");
        assertThat(saved.getPriority()).isEqualTo(Priority.LOW);
        assertThat(saved.getStatus()).isEqualTo(Status.COMPLETED);
        assertThat(saved.getSteps()).extracting(TestStep::getInstruction).containsExactly("Nuevo paso");
        assertThat(saved.getTags()).containsExactly(newTag);

        assertThat(response.id()).isEqualTo(12L);
        assertThat(response.title()).isEqualTo("Título nuevo");
        assertThat(response.status()).isEqualTo("COMPLETED");
        assertThat(response.createdAt()).isEqualTo("01/11/2026");
    }

    @Test
    void updateClearsOmittedOptionalFields() {
        allowUpdate();
        given(tagResolver.resolve(List.of())).willReturn(List.of());

        testCaseService.update(
                PROJECT_ID,
                12L,
                updateRequest(null, null, "HIGH", List.of(new StepRequest("Paso")), null, "IN_PROGRESS"));

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository).replaceChildren(captor.capture());
        assertThat(captor.getValue().getDescription()).isNull();
        assertThat(captor.getValue().getExpectedResult()).isNull();
        assertThat(captor.getValue().getTags()).isEmpty();
    }

    @Test
    void updateAllowsBothStatusTransitions() {
        allowUpdate();
        given(tagResolver.resolve(any())).willReturn(List.of());

        testCaseService.update(
                PROJECT_ID,
                12L,
                updateRequest(null, "Resultado", "HIGH", List.of(new StepRequest("Paso")), null, "COMPLETED"));
        testCaseService.update(
                PROJECT_ID,
                12L,
                updateRequest(null, null, "HIGH", List.of(new StepRequest("Paso")), null, "IN_PROGRESS"));

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository, org.mockito.Mockito.times(2)).replaceChildren(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(TestCase::getStatus)
                .containsExactly(Status.COMPLETED, Status.IN_PROGRESS);
        assertThat(captor.getAllValues().get(1).getExpectedResult()).isNull();
    }

    @Test
    void updateNumbersTheNewStepsFromOneWithoutGaps() {
        allowUpdate();
        given(tagResolver.resolve(any())).willReturn(List.of());
        UpdateTestCaseRequest request = updateRequest(
                null,
                null,
                "HIGH",
                List.of(new StepRequest("Uno"), new StepRequest("Dos"), new StepRequest("Tres")),
                null,
                "IN_PROGRESS");

        testCaseService.update(PROJECT_ID, 12L, request);

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository).replaceChildren(captor.capture());
        assertThat(captor.getValue().getSteps())
                .extracting(TestStep::getPosition)
                .containsExactly(1, 2, 3);
        assertThat(captor.getValue().getSteps())
                .extracting(TestStep::getInstruction)
                .containsExactly("Uno", "Dos", "Tres");
    }

    @Test
    void updateReplacesTheTagAssociationsWithTheResolvedTags() {
        allowUpdate();
        Tag newTag = tag(3L, "Nueva", "nueva");
        given(tagResolver.resolve(List.of("Nueva"))).willReturn(List.of(newTag));

        testCaseService.update(
                PROJECT_ID,
                12L,
                updateRequest(null, null, "HIGH", List.of(new StepRequest("Paso")), List.of("Nueva"), "IN_PROGRESS"));

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository).replaceChildren(captor.capture());
        assertThat(captor.getValue().getTags()).containsExactly(newTag);
    }

    @Test
    void updateAllowsRepeatedTitles() {
        allowUpdate();
        given(tagResolver.resolve(any())).willReturn(List.of());
        UpdateTestCaseRequest request =
                updateRequest(null, null, "HIGH", List.of(new StepRequest("Paso")), null, "IN_PROGRESS");

        testCaseService.update(PROJECT_ID, 12L, request);
        testCaseService.update(PROJECT_ID, 12L, request);

        verify(testCaseRepository, org.mockito.Mockito.times(2)).replaceChildren(any(TestCase.class));
    }

    @Test
    void updateReturnsTheCompleteDetailOfTheReplacedTestCase() {
        allowUpdate();
        Tag newTag = tag(2L, "Nueva", "nueva");
        given(tagResolver.resolve(List.of("Nueva"))).willReturn(List.of(newTag));

        TestCaseDetailResponse response = testCaseService.update(
                PROJECT_ID,
                12L,
                updateRequest(
                        "Descripción nueva",
                        "Resultado nuevo",
                        "HIGH",
                        List.of(new StepRequest("Uno"), new StepRequest("Dos")),
                        List.of("Nueva"),
                        "COMPLETED"));

        assertThat(response.id()).isEqualTo(12L);
        assertThat(response.projectId()).isEqualTo(PROJECT_ID);
        assertThat(response.description()).isEqualTo("Descripción nueva");
        assertThat(response.expectedResult()).isEqualTo("Resultado nuevo");
        assertThat(response.steps())
                .extracting(step -> step.position() + ":" + step.instruction())
                .containsExactly("1:Uno", "2:Dos");
        assertThat(response.tags()).extracting(tag -> tag.name()).containsExactly("Nueva");
    }

    @Test
    void updateResponds404WhenTheProjectDoesNotExistOrIsForeign() {
        given(tagResolver.resolve(any())).willReturn(List.of());
        given(currentUserProvider.getCurrentUser()).willReturn(USER);
        given(projectRepository.findByIdAndUserId(PROJECT_ID, 7L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> testCaseService.update(
                        PROJECT_ID,
                        12L,
                        updateRequest(null, null, "HIGH", List.of(new StepRequest("Paso")), null, "IN_PROGRESS")))
                .isInstanceOf(ProjectNotFoundException.class)
                .hasMessage("Proyecto no encontrado");

        verify(testCaseRepository, never()).replaceChildren(any(TestCase.class));
    }

    @Test
    void updateResponds404WhenTheTestCaseIsMissingForeignOrFromAnotherProject() {
        allowProject();
        given(tagResolver.resolve(any())).willReturn(List.of());
        given(testCaseRepository.findByIdAndProjectId(99L, PROJECT_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> testCaseService.update(
                        PROJECT_ID,
                        99L,
                        updateRequest(null, null, "HIGH", List.of(new StepRequest("Paso")), null, "IN_PROGRESS")))
                .isInstanceOf(TestCaseNotFoundException.class)
                .hasMessage("Test case no encontrado");

        verify(testCaseRepository, never()).replaceChildren(any(TestCase.class));
    }

    @Test
    void updateRejectsCompletedWithoutExpectedResultAsADomainDefence() {
        assertThatThrownBy(() -> testCaseService.update(
                        PROJECT_ID,
                        12L,
                        updateRequest(null, null, "HIGH", List.of(new StepRequest("Paso")), null, "COMPLETED")))
                .isInstanceOf(InvalidTestCaseStateException.class)
                .hasMessage("El resultado esperado es obligatorio cuando el estado es COMPLETED");

        verifyNoInteractions(tagResolver, projectRepository, testCaseRepository);
    }

    @Test
    void updateRejectsCompletedWithABlankExpectedResult() {
        assertThatThrownBy(() -> testCaseService.update(
                        PROJECT_ID,
                        12L,
                        updateRequest(null, " \t\n ", "HIGH", List.of(new StepRequest("Paso")), null, "COMPLETED")))
                .isInstanceOf(InvalidTestCaseStateException.class);

        verifyNoInteractions(tagResolver, projectRepository, testCaseRepository);
    }

    @Test
    void updateDoesNotChangeAnythingWhenATagConflicts() {
        given(tagResolver.resolve(any())).willThrow(new TagConflictException());

        assertThatThrownBy(() -> testCaseService.update(
                        PROJECT_ID,
                        12L,
                        updateRequest(
                                null, null, "HIGH", List.of(new StepRequest("Paso")), List.of("Nueva"), "IN_PROGRESS")))
                .isInstanceOf(TagConflictException.class)
                .hasMessage("Conflicto al crear la etiqueta");

        verifyNoInteractions(projectRepository, testCaseRepository);
    }

    @Test
    void updateRejectsAnInvalidTagBeforeTouchingTheRepositories() {
        given(tagResolver.resolve(any())).willThrow(new InvalidTagNameException(0, "La etiqueta no es válida"));

        assertThatThrownBy(() -> testCaseService.update(
                        PROJECT_ID,
                        12L,
                        updateRequest(
                                null, null, "HIGH", List.of(new StepRequest("Paso")), List.of("   "), "IN_PROGRESS")))
                .isInstanceOfSatisfying(InvalidTagNameException.class, exception -> assertThat(exception.getIndex())
                        .isZero());

        verifyNoInteractions(projectRepository, testCaseRepository);
    }

    @Test
    void deleteResponds404WhenTheProjectDoesNotExistOrIsForeign() {
        given(currentUserProvider.getCurrentUser()).willReturn(USER);
        given(projectRepository.findByIdAndUserId(PROJECT_ID, 7L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> testCaseService.delete(PROJECT_ID, 12L))
                .isInstanceOf(ProjectNotFoundException.class)
                .hasMessage("Proyecto no encontrado");

        verifyNoInteractions(testCaseRepository);
    }

    @Test
    void deleteResponds404WhenTheTestCaseIsMissingForeignOrFromAnotherProject() {
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(99L, PROJECT_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> testCaseService.delete(PROJECT_ID, 99L))
                .isInstanceOf(TestCaseNotFoundException.class)
                .hasMessage("Test case no encontrado");

        verify(testCaseRepository, never()).deleteById(any());
    }

    @Test
    void deleteRemovesOnlyTheTestCaseRow() {
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID)).willReturn(Optional.of(existingTestCase()));

        testCaseService.delete(PROJECT_ID, 12L);

        verify(testCaseRepository).deleteById(12L);
        verifyNoMoreInteractions(testCaseRepository);
    }

    @Test
    void deleteDoesNotDeleteStepsTagsOrTagAssociationsManually() {
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID)).willReturn(Optional.of(existingTestCase()));

        testCaseService.delete(PROJECT_ID, 12L);

        verify(testCaseRepository, never()).save(any(TestCase.class));
        verify(testCaseRepository, never()).replaceChildren(any(TestCase.class));
        verifyNoInteractions(tagResolver);
    }

    @Test
    void deleteResponds404OnASecondDeletion() {
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID))
                .willReturn(Optional.of(existingTestCase()))
                .willReturn(Optional.empty());

        testCaseService.delete(PROJECT_ID, 12L);

        assertThatThrownBy(() -> testCaseService.delete(PROJECT_ID, 12L)).isInstanceOf(TestCaseNotFoundException.class);

        verify(testCaseRepository, org.mockito.Mockito.times(1)).deleteById(12L);
    }

    @Test
    void createAllowsNoSteps() {
        allowProject();
        allowSave();
        given(tagResolver.resolve(any())).willReturn(List.of());

        testCaseService.create(PROJECT_ID, new CreateTestCaseRequest("Título", null, null, "HIGH", null, null));

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository).save(captor.capture());
        assertThat(captor.getValue().getSteps()).isEmpty();
    }

    @Test
    void updateStatusChangesOnlyTheStatus() {
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID)).willReturn(Optional.of(existingTestCase()));
        given(testCaseRepository.updateStatus(any(TestCase.class))).willAnswer(invocation -> invocation.getArgument(0));

        TestCaseDetailResponse response =
                testCaseService.updateStatus(PROJECT_ID, 12L, new UpdateTestCaseStatusRequest("COMPLETED"));

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository).updateStatus(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(Status.COMPLETED);
        assertThat(captor.getValue().getTitle()).isEqualTo("Título anterior");
        assertThat(captor.getValue().getSteps())
                .extracting(TestStep::getInstruction)
                .containsExactly("Paso anterior");
        assertThat(response.status()).isEqualTo("COMPLETED");
    }

    @Test
    void updateStatusAllowsInProgressWithoutExpectedResult() {
        TestCase stored = existingTestCase();
        stored.setExpectedResult(null);
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID)).willReturn(Optional.of(stored));
        given(testCaseRepository.updateStatus(any(TestCase.class))).willAnswer(invocation -> invocation.getArgument(0));

        TestCaseDetailResponse response =
                testCaseService.updateStatus(PROJECT_ID, 12L, new UpdateTestCaseStatusRequest("IN_PROGRESS"));

        assertThat(response.status()).isEqualTo("IN_PROGRESS");
    }

    @Test
    void updateStatusRejectsCompletedWhenTheStoredExpectedResultIsBlank() {
        TestCase stored = existingTestCase();
        stored.setExpectedResult(" \t\n ");
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID)).willReturn(Optional.of(stored));

        assertThatThrownBy(() ->
                        testCaseService.updateStatus(PROJECT_ID, 12L, new UpdateTestCaseStatusRequest("COMPLETED")))
                .isInstanceOf(InvalidTestCaseStateException.class);

        verify(testCaseRepository, never()).updateStatus(any(TestCase.class));
    }

    @Test
    void updateStatusResponds404WhenTheTestCaseIsMissingForeignOrFromAnotherProject() {
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(99L, PROJECT_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() ->
                        testCaseService.updateStatus(PROJECT_ID, 99L, new UpdateTestCaseStatusRequest("IN_PROGRESS")))
                .isInstanceOf(TestCaseNotFoundException.class);

        verify(testCaseRepository, never()).updateStatus(any(TestCase.class));
    }

    @Test
    void addTagAssociatesANewResolvedTag() {
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID)).willReturn(Optional.of(existingTestCase()));
        Tag newTag = tag(2L, "Nueva", "nueva");
        given(tagResolver.resolve(List.of("Nueva"))).willReturn(List.of(newTag));
        given(testCaseRepository.replaceTags(any(TestCase.class))).willAnswer(invocation -> invocation.getArgument(0));

        TestCaseDetailResponse response = testCaseService.addTag(PROJECT_ID, 12L, new AddTagRequest("Nueva"));

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository).replaceTags(captor.capture());
        assertThat(captor.getValue().getTags()).extracting(Tag::getId).containsExactlyInAnyOrder(1L, 2L);
        assertThat(response.tags()).extracting(tag -> tag.name()).containsExactly("Antigua", "Nueva");
    }

    @Test
    void addTagIsIdempotentWhenTheTagIsAlreadyAssociated() {
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID)).willReturn(Optional.of(existingTestCase()));
        given(tagResolver.resolve(List.of("Antigua"))).willReturn(List.of(tag(1L, "Antigua", "antigua")));

        TestCaseDetailResponse response = testCaseService.addTag(PROJECT_ID, 12L, new AddTagRequest("Antigua"));

        assertThat(response.tags()).extracting(tag -> tag.name()).containsExactly("Antigua");
        verify(testCaseRepository, never()).replaceTags(any(TestCase.class));
    }

    @Test
    void addTagReportsAnInvalidNameOnTheNameField() {
        given(tagResolver.resolve(any())).willThrow(new InvalidTagNameException(0, "La etiqueta no es válida"));

        assertThatThrownBy(() -> testCaseService.addTag(PROJECT_ID, 12L, new AddTagRequest("   ")))
                .isInstanceOfSatisfying(InvalidTagNameException.class, exception -> assertThat(exception.getField())
                        .isEqualTo("name"));

        verifyNoInteractions(projectRepository, testCaseRepository);
    }

    @Test
    void addTagReportsAConflictOnTheNameField() {
        given(tagResolver.resolve(any())).willThrow(new TagConflictException());

        assertThatThrownBy(() -> testCaseService.addTag(PROJECT_ID, 12L, new AddTagRequest("Nueva")))
                .isInstanceOfSatisfying(TagConflictException.class, exception -> assertThat(exception.getField())
                        .isEqualTo("name"));

        verifyNoInteractions(projectRepository, testCaseRepository);
    }

    @Test
    void removeTagKeepsOnlyTheRemainingAssociations() {
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID)).willReturn(Optional.of(existingTestCase()));
        given(testCaseRepository.replaceTags(any(TestCase.class))).willAnswer(invocation -> invocation.getArgument(0));

        testCaseService.removeTag(PROJECT_ID, 12L, 1L);

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository).replaceTags(captor.capture());
        assertThat(captor.getValue().getTags()).isEmpty();
    }

    @Test
    void removeTagResponds404WhenTheTagIsNotAssociated() {
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID)).willReturn(Optional.of(existingTestCase()));

        assertThatThrownBy(() -> testCaseService.removeTag(PROJECT_ID, 12L, 99L))
                .isInstanceOf(TagNotFoundException.class)
                .hasMessage("Etiqueta no encontrada");

        verify(testCaseRepository, never()).replaceTags(any(TestCase.class));
    }

    @Test
    void upsertStepReplacesAnExistingPosition() {
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID)).willReturn(Optional.of(existingTestCase()));
        given(testCaseRepository.replaceSteps(any(TestCase.class))).willAnswer(invocation -> invocation.getArgument(0));

        TestCaseDetailResponse response =
                testCaseService.upsertStep(PROJECT_ID, 12L, 1, new UpsertStepRequest("Nuevo paso"));

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository).replaceSteps(captor.capture());
        assertThat(captor.getValue().getSteps())
                .extracting(TestStep::getPosition, TestStep::getInstruction)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(1, "Nuevo paso"));
        assertThat(response.steps())
                .extracting(step -> step.position() + ":" + step.instruction())
                .containsExactly("1:Nuevo paso");
    }

    @Test
    void upsertStepAppendsAtTheNextPosition() {
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID)).willReturn(Optional.of(existingTestCase()));
        given(testCaseRepository.replaceSteps(any(TestCase.class))).willAnswer(invocation -> invocation.getArgument(0));

        testCaseService.upsertStep(PROJECT_ID, 12L, 2, new UpsertStepRequest("Añadido"));

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository).replaceSteps(captor.capture());
        assertThat(captor.getValue().getSteps())
                .extracting(TestStep::getPosition, TestStep::getInstruction)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(1, "Paso anterior"),
                        org.assertj.core.groups.Tuple.tuple(2, "Añadido"));
    }

    @Test
    void upsertStepRejectsAPositionBeyondTheNextOneOrBelowOne() {
        allowProject();
        given(testCaseRepository.findByIdAndProjectId(12L, PROJECT_ID)).willReturn(Optional.of(existingTestCase()));

        assertThatThrownBy(() -> testCaseService.upsertStep(PROJECT_ID, 12L, 3, new UpsertStepRequest("Paso")))
                .isInstanceOf(InvalidStepPositionException.class);
        assertThatThrownBy(() -> testCaseService.upsertStep(PROJECT_ID, 12L, 0, new UpsertStepRequest("Paso")))
                .isInstanceOf(InvalidStepPositionException.class);

        verify(testCaseRepository, never()).replaceSteps(any(TestCase.class));
    }
}
