package es.test.manager.application.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import es.test.manager.application.dto.testcase.TagResponse;
import es.test.manager.application.dto.testcase.TestCaseDetailResponse;
import es.test.manager.application.dto.testcase.TestCaseStepResponse;
import es.test.manager.application.dto.testcase.TestCaseSummaryResponse;
import es.test.manager.domain.model.Priority;
import es.test.manager.domain.model.Status;
import es.test.manager.domain.model.Tag;
import es.test.manager.domain.model.TestCase;
import es.test.manager.domain.model.TestStep;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

/** MapStruct mapping from the test case domain model to the response DTOs (RF-021 a RF-031, RF-044, RF-063). */
class TestCaseDtoMapperTest {

    private final TestCaseDtoMapper mapper = Mappers.getMapper(TestCaseDtoMapper.class);

    private static TestCase testCase() {
        return TestCase.builder()
                .id(12L)
                .projectId(3L)
                .title("Login con credenciales válidas")
                .description("Comprobar el acceso")
                .expectedResult("El usuario accede")
                .priority(Priority.HIGH)
                .status(Status.COMPLETED)
                .createdAt(LocalDateTime.of(2026, 11, 17, 10, 30))
                .steps(List.of(
                        TestStep.builder()
                                .id(100L)
                                .testCaseId(12L)
                                .position(1)
                                .instruction("Abrir login")
                                .build(),
                        TestStep.builder()
                                .id(101L)
                                .testCaseId(12L)
                                .position(2)
                                .instruction("Pulsar Entrar")
                                .build()))
                .tags(List.of(
                        Tag.builder()
                                .id(1L)
                                .name("funcional")
                                .normalizedName("funcional")
                                .build(),
                        Tag.builder()
                                .id(2L)
                                .name("Regresión")
                                .normalizedName("regresion")
                                .build()))
                .build();
    }

    @Test
    void mapsEveryDetailField() {
        TestCaseDetailResponse response = mapper.toDetail(testCase());

        assertThat(response.id()).isEqualTo(12L);
        assertThat(response.projectId()).isEqualTo(3L);
        assertThat(response.title()).isEqualTo("Login con credenciales válidas");
        assertThat(response.description()).isEqualTo("Comprobar el acceso");
        assertThat(response.expectedResult()).isEqualTo("El usuario accede");
        assertThat(response.priority()).isEqualTo("HIGH");
        assertThat(response.status()).isEqualTo("COMPLETED");
        assertThat(response.createdAt()).isEqualTo("17/11/2026");
        assertThat(response.tags()).containsExactly(new TagResponse(1L, "funcional"), new TagResponse(2L, "Regresión"));
        assertThat(response.steps())
                .containsExactly(
                        new TestCaseStepResponse(1, "Abrir login"), new TestCaseStepResponse(2, "Pulsar Entrar"));
    }

    @Test
    void mapsEverySummaryFieldWithoutExpectedResultOrSteps() {
        TestCaseSummaryResponse response = mapper.toSummary(testCase());

        assertThat(response.id()).isEqualTo(12L);
        assertThat(response.projectId()).isEqualTo(3L);
        assertThat(response.title()).isEqualTo("Login con credenciales válidas");
        assertThat(response.description()).isEqualTo("Comprobar el acceso");
        assertThat(response.priority()).isEqualTo("HIGH");
        assertThat(response.status()).isEqualTo("COMPLETED");
        assertThat(response.createdAt()).isEqualTo("17/11/2026");
        assertThat(response.tags()).containsExactly(new TagResponse(1L, "funcional"), new TagResponse(2L, "Regresión"));

        Set<String> componentNames = Arrays.stream(TestCaseSummaryResponse.class.getRecordComponents())
                .map(component -> component.getName())
                .collect(Collectors.toSet());
        assertThat(componentNames).doesNotContain("expectedResult", "steps");
    }

    @Test
    void keepsNullOptionalsAsNull() {
        TestCase testCase = testCase();
        testCase.setDescription(null);
        testCase.setExpectedResult(null);

        TestCaseDetailResponse detail = mapper.toDetail(testCase);
        TestCaseSummaryResponse summary = mapper.toSummary(testCase);

        assertThat(detail.description()).isNull();
        assertThat(detail.expectedResult()).isNull();
        assertThat(summary.description()).isNull();
    }

    @Test
    void mapsEmptyListsAsEmptyLists() {
        TestCase testCase = testCase();
        testCase.setSteps(List.of());
        testCase.setTags(List.of());

        TestCaseDetailResponse detail = mapper.toDetail(testCase);

        assertThat(detail.steps()).isEmpty();
        assertThat(detail.tags()).isEmpty();
    }

    @Test
    void formatsTheDateWithLeadingZeros() {
        TestCase testCase = testCase();
        testCase.setCreatedAt(LocalDateTime.of(2026, 1, 5, 0, 0));

        assertThat(mapper.toDetail(testCase).createdAt()).isEqualTo("05/01/2026");
    }

    @Test
    void mapsListsPreservingTheirOrder() {
        TestCase first = testCase();
        TestCase second = testCase();
        second.setId(13L);

        assertThat(mapper.toSummaries(List.of(first, second)))
                .extracting(TestCaseSummaryResponse::id)
                .containsExactly(12L, 13L);
    }
}
