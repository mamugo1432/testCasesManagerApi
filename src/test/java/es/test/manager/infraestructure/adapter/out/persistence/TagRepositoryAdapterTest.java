package es.test.manager.infraestructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import es.test.manager.domain.exception.TagConflictException;
import es.test.manager.domain.model.Tag;
import es.test.manager.infraestructure.mapper.TagMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

/** Persistence adapter for global tags (RF-019, RF-039, RF-058 a RF-066). */
@ExtendWith(MockitoExtension.class)
class TagRepositoryAdapterTest {

    @Mock
    private TagJpaRepository tagJpaRepository;

    private TagRepositoryAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new TagRepositoryAdapter(tagJpaRepository, Mappers.getMapper(TagMapper.class));
    }

    private static TagJpaEntity entity(long id, String name, String normalizedName) {
        TagJpaEntity entity = new TagJpaEntity();
        entity.setId(id);
        entity.setName(name);
        entity.setNormalizedName(normalizedName);
        return entity;
    }

    @Test
    void findsTheTagsByTheirNormalizedNamesAndMapsThemToTheDomain() {
        given(tagJpaRepository.findByNormalizedNameIn(List.of("funcional", "regresion")))
                .willReturn(List.of(entity(1L, "Funcional", "funcional"), entity(2L, "Regresión", "regresion")));

        List<Tag> tags = adapter.findByNormalizedNames(List.of("funcional", "regresion"));

        assertThat(tags).extracting(Tag::getId).containsExactly(1L, 2L);
        assertThat(tags).extracting(Tag::getName).containsExactly("Funcional", "Regresión");
        assertThat(tags).extracting(Tag::getNormalizedName).containsExactly("funcional", "regresion");
        verify(tagJpaRepository).findByNormalizedNameIn(List.of("funcional", "regresion"));
    }

    @Test
    void doesNotQueryForNullOrEmptyNames() {
        assertThat(adapter.findByNormalizedNames(null)).isEmpty();
        assertThat(adapter.findByNormalizedNames(List.of())).isEmpty();

        verifyNoInteractions(tagJpaRepository);
    }

    @Test
    void savesTheNewTagsWithFlushAndReturnsThePersistedOnes() {
        given(tagJpaRepository.saveAllAndFlush(any())).willReturn(List.of(entity(9L, "Nueva", "nueva")));

        List<Tag> tags = adapter.saveAll(
                List.of(Tag.builder().name("Nueva").normalizedName("nueva").build()));

        assertThat(tags).singleElement().extracting(Tag::getId).isEqualTo(9L);
        verify(tagJpaRepository).saveAllAndFlush(any());
    }

    @Test
    void translatesAUniqueViolationIntoAConflictWithoutRetryingOrRereading() {
        given(tagJpaRepository.saveAllAndFlush(any())).willThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> adapter.saveAll(List.of(
                        Tag.builder().name("Nueva").normalizedName("nueva").build())))
                .isInstanceOf(TagConflictException.class)
                .hasMessage("Conflicto al crear la etiqueta");

        verify(tagJpaRepository, times(1)).saveAllAndFlush(any());
        verify(tagJpaRepository, never()).findByNormalizedNameIn(any());
    }
}
