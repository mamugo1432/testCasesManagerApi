package es.test.manager.infraestructure.mapper;

import es.test.manager.domain.model.TestCase;
import es.test.manager.infraestructure.adapter.out.persistence.TestCaseJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapping between {@link TestCaseJpaEntity} and {@link TestCase}. Tag links are composed
 * by the adapter and children are written through the entity collections, so they are ignored here.
 * It neither maps DTOs nor formats dates (RF-003, RF-009, RF-063).
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, uses = TestStepMapper.class)
public interface TestCaseMapper {

    @Mapping(target = "tags", ignore = true)
    TestCase toDomain(TestCaseJpaEntity entity);

    /** Listing projection: it never reads the lazy step or tag-link collections (RF-021 a RF-026). */
    @Mapping(target = "steps", ignore = true)
    @Mapping(target = "tags", ignore = true)
    TestCase toSummaryDomain(TestCaseJpaEntity entity);

    @Mapping(target = "steps", ignore = true)
    @Mapping(target = "tagLinks", ignore = true)
    TestCaseJpaEntity toEntity(TestCase testCase);
}
