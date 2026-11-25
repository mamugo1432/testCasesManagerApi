package es.test.manager.infraestructure.adapter.out.persistence;

import es.test.manager.domain.exception.TagConflictException;
import es.test.manager.domain.model.Tag;
import es.test.manager.domain.port.out.TagRepository;
import es.test.manager.infraestructure.mapper.TagMapper;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

/**
 * JPA adapter implementing {@link TagRepository}. New tags are flushed so a concurrent
 * UNIQUE(normalized_name) violation surfaces here and becomes a 409 without retrying or re-reading
 * (RF-019, RF-039, RF-058 a RF-066).
 */
@Repository
@RequiredArgsConstructor
public class TagRepositoryAdapter implements TagRepository {

    private final TagJpaRepository tagJpaRepository;
    private final TagMapper tagMapper;

    @Override
    public List<Tag> findByNormalizedNames(Collection<String> normalizedNames) {
        if (normalizedNames == null || normalizedNames.isEmpty()) {
            return List.of();
        }
        return tagJpaRepository.findByNormalizedNameIn(normalizedNames).stream()
                .map(tagMapper::toDomain)
                .toList();
    }

    @Override
    public List<Tag> saveAll(List<Tag> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }
        try {
            List<TagJpaEntity> entities = tags.stream().map(tagMapper::toEntity).toList();
            return tagJpaRepository.saveAllAndFlush(entities).stream()
                    .map(tagMapper::toDomain)
                    .toList();
        } catch (DataIntegrityViolationException exception) {
            throw new TagConflictException();
        }
    }
}
