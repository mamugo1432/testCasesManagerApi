package es.test.manager.infraestructure.mapper;

import es.test.manager.domain.model.Tag;
import es.test.manager.infraestructure.adapter.out.persistence.TagJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

/** MapStruct mapping between {@link TagJpaEntity} and {@link Tag} (RF-058 a RF-066). */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface TagMapper {

    Tag toDomain(TagJpaEntity entity);

    TagJpaEntity toEntity(Tag tag);
}
