package es.test.manager.infraestructure.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import es.test.manager.domain.model.TestStep;
import es.test.manager.infraestructure.adapter.out.persistence.TestCaseJpaEntity;
import es.test.manager.infraestructure.adapter.out.persistence.TestStepJpaEntity;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

/** Entity/domain mapping of a test step, without DTOs or date formatting (RF-013, RF-049 a RF-057). */
class TestStepMapperTest {

    private final TestStepMapper mapper = Mappers.getMapper(TestStepMapper.class);

    @Test
    void mapsTheEntityToTheDomainModelIncludingTheOwningTestCaseId() {
        TestCaseJpaEntity testCase = new TestCaseJpaEntity();
        testCase.setId(12L);
        TestStepJpaEntity entity = new TestStepJpaEntity();
        entity.setId(100L);
        entity.setTestCase(testCase);
        entity.setInstruction("Abrir login");
        entity.setPosition(2);

        TestStep step = mapper.toDomain(entity);

        assertThat(step.getId()).isEqualTo(100L);
        assertThat(step.getTestCaseId()).isEqualTo(12L);
        assertThat(step.getInstruction()).isEqualTo("Abrir login");
        assertThat(step.getPosition()).isEqualTo(2);
    }

    @Test
    void mapsTheDomainModelToTheEntityWithoutFixingTheOwningSide() {
        TestStep step = TestStep.builder()
                .id(100L)
                .testCaseId(12L)
                .instruction("Abrir login")
                .position(2)
                .build();

        TestStepJpaEntity entity = mapper.toEntity(step);

        assertThat(entity.getId()).isEqualTo(100L);
        assertThat(entity.getInstruction()).isEqualTo("Abrir login");
        assertThat(entity.getPosition()).isEqualTo(2);
        assertThat(entity.getTestCase()).isNull();
    }

    @Test
    void mapsNullToNull() {
        assertThat(mapper.toDomain(null)).isNull();
        assertThat(mapper.toEntity(null)).isNull();
    }
}
