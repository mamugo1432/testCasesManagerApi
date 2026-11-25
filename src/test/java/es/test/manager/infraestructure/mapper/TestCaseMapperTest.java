package es.test.manager.infraestructure.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import es.test.manager.domain.model.Priority;
import es.test.manager.domain.model.Status;
import es.test.manager.domain.model.TestCase;
import es.test.manager.domain.model.TestStep;
import es.test.manager.infraestructure.adapter.out.persistence.TestCaseJpaEntity;
import es.test.manager.infraestructure.adapter.out.persistence.TestStepJpaEntity;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

/** Entity/domain mapping of a test case, without DTOs or date formatting (RF-003, RF-009, RF-063). */
class TestCaseMapperTest {

    private TestCaseMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = Mappers.getMapper(TestCaseMapper.class);
        ReflectionTestUtils.setField(mapper, "testStepMapper", Mappers.getMapper(TestStepMapper.class));
    }

    private static TestCaseJpaEntity entity() {
        TestCaseJpaEntity entity = new TestCaseJpaEntity();
        entity.setId(12L);
        entity.setProjectId(3L);
        entity.setTitle("Login válido");
        entity.setDescription("Comprobar el acceso");
        entity.setExpectedResult("El usuario accede");
        entity.setPriority(Priority.HIGH);
        entity.setStatus(Status.COMPLETED);
        entity.setCreatedAt(LocalDateTime.of(2026, 11, 17, 10, 30));
        TestStepJpaEntity step = new TestStepJpaEntity();
        step.setId(100L);
        step.setTestCase(entity);
        step.setInstruction("Abrir login");
        step.setPosition(1);
        entity.setSteps(new ArrayList<>(List.of(step)));
        return entity;
    }

    @Test
    void mapsEveryScalarFieldAndTheStepsFromTheEntity() {
        TestCase testCase = mapper.toDomain(entity());

        assertThat(testCase.getId()).isEqualTo(12L);
        assertThat(testCase.getProjectId()).isEqualTo(3L);
        assertThat(testCase.getTitle()).isEqualTo("Login válido");
        assertThat(testCase.getDescription()).isEqualTo("Comprobar el acceso");
        assertThat(testCase.getExpectedResult()).isEqualTo("El usuario accede");
        assertThat(testCase.getPriority()).isEqualTo(Priority.HIGH);
        assertThat(testCase.getStatus()).isEqualTo(Status.COMPLETED);
        assertThat(testCase.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 17, 10, 30));
        assertThat(testCase.getSteps()).extracting(TestStep::getInstruction).containsExactly("Abrir login");
        assertThat(testCase.getSteps().getFirst().getTestCaseId()).isEqualTo(12L);
    }

    @Test
    void mapsTheSummaryWithoutTouchingTheStepCollection() {
        TestCaseJpaEntity entity = entity();
        entity.setSteps(null);

        TestCase testCase = mapper.toSummaryDomain(entity);

        assertThat(testCase.getId()).isEqualTo(12L);
        assertThat(testCase.getSteps()).isEmpty();
        assertThat(testCase.getTags()).isEmpty();
    }

    @Test
    void mapsTheDomainModelToTheEntityWithoutChildren() {
        TestCase testCase = TestCase.builder()
                .id(12L)
                .projectId(3L)
                .title("Login válido")
                .description("Comprobar el acceso")
                .expectedResult("El usuario accede")
                .priority(Priority.MEDIUM)
                .status(Status.IN_PROGRESS)
                .createdAt(LocalDateTime.of(2026, 11, 17, 10, 30))
                .steps(List.of(
                        TestStep.builder().position(1).instruction("Abrir").build()))
                .build();

        TestCaseJpaEntity entity = mapper.toEntity(testCase);

        assertThat(entity.getId()).isEqualTo(12L);
        assertThat(entity.getProjectId()).isEqualTo(3L);
        assertThat(entity.getTitle()).isEqualTo("Login válido");
        assertThat(entity.getDescription()).isEqualTo("Comprobar el acceso");
        assertThat(entity.getExpectedResult()).isEqualTo("El usuario accede");
        assertThat(entity.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(entity.getStatus()).isEqualTo(Status.IN_PROGRESS);
        assertThat(entity.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 17, 10, 30));
        assertThat(entity.getSteps()).isEmpty();
        assertThat(entity.getTagLinks()).isEmpty();
    }

    @Test
    void mapsNullToNull() {
        assertThat(mapper.toDomain(null)).isNull();
        assertThat(mapper.toSummaryDomain(null)).isNull();
        assertThat(mapper.toEntity(null)).isNull();
    }
}
