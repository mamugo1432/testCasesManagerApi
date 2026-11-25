package es.test.manager.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import es.test.manager.domain.exception.InvalidTagNameException;
import es.test.manager.domain.exception.TagConflictException;
import es.test.manager.domain.model.Tag;
import es.test.manager.domain.port.out.TagRepository;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

/** Tag resolution: normalization, deduplication, reuse, creation and 409 conflict (RF-015, RF-016, RF-019, RF-039, RF-058 a RF-066). */
@ExtendWith(MockitoExtension.class)
class TagResolverTest {

    @Mock
    private TagRepository tagRepository;

    private TagResolver tagResolver;

    @BeforeEach
    void setUp() {
        tagResolver = new TagResolver(tagRepository);
    }

    private static Tag tag(long id, String name, String normalizedName) {
        return Tag.builder().id(id).name(name).normalizedName(normalizedName).build();
    }

    @Test
    void deduplicatesByNormalizedNameKeepingTheFirstVisibleName() {
        given(tagRepository.findByNormalizedNames(anyCollection())).willReturn(List.of());
        given(tagRepository.saveAll(any())).willAnswer(invocation -> invocation.getArgument(0));

        List<Tag> resolved = tagResolver.resolve(List.of("Regresión", "REGRESION", "regresion", " regresion "));

        assertThat(resolved).singleElement().extracting(Tag::getName).isEqualTo("Regresión");
        ArgumentCaptor<Collection<String>> keys = ArgumentCaptor.forClass(Collection.class);
        verify(tagRepository).findByNormalizedNames(keys.capture());
        assertThat(keys.getValue()).containsExactly("regresion");
        ArgumentCaptor<List<Tag>> created = ArgumentCaptor.forClass(List.class);
        verify(tagRepository).saveAll(created.capture());
        assertThat(created.getValue())
                .singleElement()
                .extracting(Tag::getNormalizedName)
                .isEqualTo("regresion");
    }

    @Test
    void reusesAnExistingTagAndKeepsItsPersistedVisibleName() {
        Tag existing = tag(5L, "Regresión", "regresion");
        given(tagRepository.findByNormalizedNames(anyCollection())).willReturn(List.of(existing));

        List<Tag> resolved = tagResolver.resolve(List.of("REGRESION"));

        assertThat(resolved).containsExactly(existing);
        verify(tagRepository, never()).saveAll(any());
    }

    @Test
    void createsOnlyTheMissingTagsInFirstAppearanceOrder() {
        Tag existing = tag(5L, "Regresión", "regresion");
        Tag created = tag(9L, "Nueva", "nueva");
        given(tagRepository.findByNormalizedNames(anyCollection())).willReturn(List.of(existing));
        given(tagRepository.saveAll(any())).willReturn(List.of(created));

        List<Tag> resolved = tagResolver.resolve(List.of("Regresión", "Nueva", "regresion"));

        assertThat(resolved).containsExactly(existing, created);
        ArgumentCaptor<List<Tag>> createdCaptor = ArgumentCaptor.forClass(List.class);
        verify(tagRepository).saveAll(createdCaptor.capture());
        assertThat(createdCaptor.getValue())
                .singleElement()
                .extracting(Tag::getName)
                .isEqualTo("Nueva");
    }

    @Test
    void returnsTagsInFirstAppearanceOrder() {
        given(tagRepository.findByNormalizedNames(anyCollection())).willReturn(List.of());
        given(tagRepository.saveAll(any())).willAnswer(invocation -> invocation.getArgument(0));

        List<Tag> resolved = tagResolver.resolve(List.of("Beta", "Alfa", "beta"));

        assertThat(resolved).extracting(Tag::getName).containsExactly("Beta", "Alfa");
        ArgumentCaptor<Collection<String>> keys = ArgumentCaptor.forClass(Collection.class);
        verify(tagRepository).findByNormalizedNames(keys.capture());
        assertThat(keys.getValue()).containsExactly("beta", "alfa");
    }

    @Test
    void rejectsAnInvalidTagWithItsRequestIndexBeforeAccessingTheRepository() {
        assertThatThrownBy(() -> tagResolver.resolve(List.of("ok", "   ")))
                .isInstanceOfSatisfying(InvalidTagNameException.class, exception -> assertThat(exception.getIndex())
                        .isEqualTo(1));

        verifyNoInteractions(tagRepository);
    }

    @Test
    void translatesAUniqueViolationIntoAConflictWithoutRetryingOrRereading() {
        given(tagRepository.findByNormalizedNames(anyCollection())).willReturn(List.of());
        given(tagRepository.saveAll(any())).willThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> tagResolver.resolve(List.of("Nueva"))).isInstanceOf(TagConflictException.class);

        verify(tagRepository, times(1)).findByNormalizedNames(anyCollection());
        verify(tagRepository, times(1)).saveAll(any());
    }

    @Test
    void doesNotTouchTheRepositoryForNullOrEmptyTags() {
        assertThat(tagResolver.resolve(null)).isEmpty();
        assertThat(tagResolver.resolve(List.of())).isEmpty();

        verifyNoInteractions(tagRepository);
    }

    @Test
    void usesTheTagsReturnedByTheRepositoryAfterCreatingThem() {
        given(tagRepository.findByNormalizedNames(anyCollection())).willReturn(List.of());
        given(tagRepository.saveAll(any())).willReturn(List.of(tag(9L, "Nueva", "nueva")));

        List<Tag> resolved = tagResolver.resolve(List.of("Nueva"));

        assertThat(resolved).singleElement().extracting(Tag::getId).isEqualTo(9L);
    }
}
