package es.test.manager.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import es.test.manager.application.dto.testcase.CreateTestCaseRequest;
import es.test.manager.application.dto.testcase.StepRequest;
import es.test.manager.application.dto.testcase.TestCaseDetailResponse;
import es.test.manager.application.mapper.TestCaseDtoMapper;
import es.test.manager.domain.exception.InvalidTagNameException;
import es.test.manager.domain.exception.ProjectNotFoundException;
import es.test.manager.domain.exception.TagConflictException;
import es.test.manager.domain.model.AuthenticatedUser;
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
}
