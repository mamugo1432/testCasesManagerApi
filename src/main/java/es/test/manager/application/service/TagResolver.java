package es.test.manager.application.service;

import es.test.manager.domain.exception.TagConflictException;
import es.test.manager.domain.model.Tag;
import es.test.manager.domain.model.TagName;
import es.test.manager.domain.port.out.TagRepository;
import es.test.manager.domain.service.TagNormalizer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * Resolves the tag names of one request: normalizes them in backend, deduplicates by normalized
 * name, reuses the existing persisted tags, creates the missing ones and translates a unique
 * violation into a 409 without retrying or re-reading (RF-015, RF-016, RF-019, RF-039, RF-058 a
 * RF-066).
 */
@Service
@RequiredArgsConstructor
public class TagResolver {

    private final TagRepository tagRepository;
    private final TagNormalizer tagNormalizer = new TagNormalizer();

    /**
     * Returns one tag per distinct normalized name, in first appearance order.
     *
     * @param rawNames tag names exactly as received; null or empty means no tags
     * @throws es.test.manager.domain.exception.InvalidTagNameException if a name is invalid
     * @throws TagConflictException if a new tag collides with UNIQUE(normalized_name)
     */
    public List<Tag> resolve(List<String> rawNames) {
        if (rawNames == null || rawNames.isEmpty()) {
            return List.of();
        }

        Map<String, TagName> distinctNames = new LinkedHashMap<>();
        for (int index = 0; index < rawNames.size(); index++) {
            TagName tagName = tagNormalizer.normalize(index, rawNames.get(index));
            distinctNames.putIfAbsent(tagName.getNormalizedName(), tagName);
        }

        Map<String, Tag> tagsByNormalizedName = tagRepository.findByNormalizedNames(distinctNames.keySet()).stream()
                .collect(Collectors.toMap(Tag::getNormalizedName, Function.identity()));

        List<Tag> missingTags = distinctNames.values().stream()
                .filter(tagName -> !tagsByNormalizedName.containsKey(tagName.getNormalizedName()))
                .map(tagName -> Tag.builder()
                        .name(tagName.getVisibleName())
                        .normalizedName(tagName.getNormalizedName())
                        .build())
                .toList();

        if (!missingTags.isEmpty()) {
            try {
                tagRepository
                        .saveAll(missingTags)
                        .forEach(tag -> tagsByNormalizedName.put(tag.getNormalizedName(), tag));
            } catch (DataIntegrityViolationException exception) {
                throw new TagConflictException();
            }
        }

        return distinctNames.keySet().stream().map(tagsByNormalizedName::get).toList();
    }
}
