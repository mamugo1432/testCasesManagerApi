package es.test.manager.infraestructure.mapper;

import es.test.manager.domain.model.TestStep;
import es.test.manager.infraestructure.adapter.out.persistence.TestStepJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapping between {@link TestStepJpaEntity} and {@link TestStep}. The owning side is set
 * by the persistence adapter, so it is ignored here (RF-013, RF-049 a RF-057).
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface TestStepMapper {

    @Mapping(target = "testCaseId", source = "testCase.id")
    TestStep toDomain(TestStepJpaEntity entity);

    @Mapping(target = "testCase", ignore = true)
    @Mapping(target = "id", ignore = true)
    TestStepJpaEntity toEntity(TestStep testStep);
}
