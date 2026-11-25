package es.test.manager.infraestructure.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import es.test.manager.domain.model.Tag;
import es.test.manager.infraestructure.adapter.out.persistence.TagJpaEntity;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

/** Entity/domain mapping of a tag, preserving name and normalized name (RF-063, RF-058 a RF-066). */
class TagMapperTest {

    private final TagMapper mapper = Mappers.getMapper(TagMapper.class);

    @Test
    void mapsTheEntityToTheDomainModel() {
        TagJpaEntity entity = new TagJpaEntity();
        entity.setId(5L);
        entity.setName("Regresión");
        entity.setNormalizedName("regresion");

        Tag tag = mapper.toDomain(entity);

        assertThat(tag.getId()).isEqualTo(5L);
        assertThat(tag.getName()).isEqualTo("Regresión");
        assertThat(tag.getNormalizedName()).isEqualTo("regresion");
    }

    @Test
    void mapsTheDomainModelToTheEntity() {
        Tag tag = Tag.builder()
                .id(5L)
                .name("Regresión")
                .normalizedName("regresion")
                .build();

        TagJpaEntity entity = mapper.toEntity(tag);

        assertThat(entity.getId()).isEqualTo(5L);
        assertThat(entity.getName()).isEqualTo("Regresión");
        assertThat(entity.getNormalizedName()).isEqualTo("regresion");
    }

    @Test
    void mapsANewTagWithoutId() {
        Tag tag = Tag.builder().name("Nueva").normalizedName("nueva").build();

        TagJpaEntity entity = mapper.toEntity(tag);

        assertThat(entity.getId()).isNull();
        assertThat(entity.getNormalizedName()).isEqualTo("nueva");
    }

    @Test
    void mapsNullToNull() {
        assertThat(mapper.toDomain(null)).isNull();
        assertThat(mapper.toEntity(null)).isNull();
    }
}
