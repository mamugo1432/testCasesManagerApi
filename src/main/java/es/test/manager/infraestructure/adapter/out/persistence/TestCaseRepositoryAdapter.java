package es.test.manager.infraestructure.adapter.out.persistence;

import es.test.manager.domain.exception.TestCaseNotFoundException;
import es.test.manager.domain.model.PageResult;
import es.test.manager.domain.model.Tag;
import es.test.manager.domain.model.TestCase;
import es.test.manager.domain.model.TestStep;
import es.test.manager.domain.port.out.TestCaseRepository;
import es.test.manager.infraestructure.mapper.TagMapper;
import es.test.manager.infraestructure.mapper.TestCaseMapper;
import es.test.manager.infraestructure.mapper.TestStepMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * JPA adapter implementing {@link TestCaseRepository}. It keeps both sides of the bidirectional
 * relations, composes the domain from entities and leaves the delete cascade to MySQL (RF-003,
 * RF-004, RF-021 a RF-048).
 */
@Repository
@RequiredArgsConstructor
public class TestCaseRepositoryAdapter implements TestCaseRepository {

    private final TestCaseJpaRepository testCaseJpaRepository;
    private final TestStepJpaRepository testStepJpaRepository;
    private final TestCaseTagJpaRepository testCaseTagJpaRepository;
    private final TestCaseMapper testCaseMapper;
    private final TestStepMapper testStepMapper;
    private final TagMapper tagMapper;

    /** RF-007 a RF-020, RF-049 a RF-057: persists the test case, its steps and its tag links. */
    @Override
    @Transactional
    public TestCase save(TestCase testCase) {
        TestCaseJpaEntity entity = testCaseMapper.toEntity(testCase);
        entity.setSteps(toStepEntities(entity, testCase.getSteps()));
        entity.setTagLinks(toTagLinkEntities(entity, testCase.getTags()));

        return toDomainWithTags(testCaseJpaRepository.saveAndFlush(entity));
    }

    /** RF-028 a RF-031: composes the detail with its ordered steps and its tags. */
    @Override
    @Transactional(readOnly = true)
    public Optional<TestCase> findByIdAndProjectId(Long id, Long projectId) {
        return testCaseJpaRepository.findByIdAndProjectId(id, projectId).map(this::toDomainWithTags);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<TestCase> findPageByProjectId(Long projectId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<TestCaseJpaEntity> result = testCaseJpaRepository.findByProjectId(projectId, pageable);

        List<TestCase> content = result.getContent().stream()
                .map(testCaseMapper::toSummaryDomain)
                .collect(Collectors.toCollection(ArrayList::new));

        if (!content.isEmpty()) {
            List<Long> testCaseIds = content.stream().map(TestCase::getId).toList();
            Map<Long, List<Tag>> tagsByTestCaseId = testCaseTagJpaRepository.findRowsByTestCaseIds(testCaseIds).stream()
                    .collect(Collectors.groupingBy(
                            TestCaseTagRow::testCaseId,
                            Collectors.mapping(
                                    row -> Tag.builder()
                                            .id(row.tagId())
                                            .name(row.name())
                                            .build(),
                                    Collectors.toList())));
            content.forEach(testCase -> testCase.setTags(tagsByTestCaseId.getOrDefault(testCase.getId(), List.of())));
        }

        return PageResult.<TestCase>builder()
                .content(content)
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .build();
    }

    /** RF-044: deletes the row and lets MySQL cascade the steps and the tag links. */
    @Override
    @Transactional
    public void deleteById(Long id) {
        testCaseJpaRepository.deleteById(id);
    }

    @Override
    @Transactional
    public TestCase replaceChildren(TestCase testCase) {
        TestCaseJpaEntity entity = findEntity(testCase);

        entity.setTitle(testCase.getTitle());
        entity.setDescription(testCase.getDescription());
        entity.setExpectedResult(testCase.getExpectedResult());
        entity.setPriority(testCase.getPriority());
        entity.setStatus(testCase.getStatus());

        if (entity.getSteps() == null) {
            entity.setSteps(new ArrayList<>());
        }
        if (entity.getTagLinks() == null) {
            entity.setTagLinks(new ArrayList<>());
        }
        entity.getSteps().clear();
        entity.getTagLinks().clear();
        testCaseJpaRepository.flush();

        List<TestStepJpaEntity> steps = new ArrayList<>(toStepEntities(entity, testCase.getSteps()));
        testStepJpaRepository.saveAll(steps);
        entity.getSteps().addAll(steps);

        List<TestCaseTagJpaEntity> tagLinks = new ArrayList<>(toTagLinkEntities(entity, testCase.getTags()));
        testCaseTagJpaRepository.saveAll(tagLinks);
        entity.getTagLinks().addAll(tagLinks);

        return toDomainWithTags(testCaseJpaRepository.saveAndFlush(entity));
    }

    @Override
    @Transactional
    public TestCase updateStatus(TestCase testCase) {
        TestCaseJpaEntity entity = findEntity(testCase);
        entity.setStatus(testCase.getStatus());
        return toDomainWithTags(testCaseJpaRepository.saveAndFlush(entity));
    }

    @Override
    @Transactional
    public TestCase replaceTags(TestCase testCase) {
        TestCaseJpaEntity entity = findEntity(testCase);

        if (entity.getTagLinks() == null) {
            entity.setTagLinks(new ArrayList<>());
        }
        entity.getTagLinks().clear();
        testCaseJpaRepository.flush();

        List<TestCaseTagJpaEntity> tagLinks = new ArrayList<>(toTagLinkEntities(entity, testCase.getTags()));
        testCaseTagJpaRepository.saveAll(tagLinks);
        entity.getTagLinks().addAll(tagLinks);

        return toDomainWithTags(entity);
    }

    @Override
    @Transactional
    public TestCase replaceSteps(TestCase testCase) {
        TestCaseJpaEntity entity = findEntity(testCase);

        if (entity.getSteps() == null) {
            entity.setSteps(new ArrayList<>());
        }
        entity.getSteps().clear();
        testCaseJpaRepository.flush();

        List<TestStepJpaEntity> steps = new ArrayList<>(toStepEntities(entity, testCase.getSteps()));
        testStepJpaRepository.saveAll(steps);
        entity.getSteps().addAll(steps);

        return toDomainWithTags(entity);
    }

    private TestCaseJpaEntity findEntity(TestCase testCase) {
        return testCaseJpaRepository
                .findByIdAndProjectId(testCase.getId(), testCase.getProjectId())
                .orElseThrow(TestCaseNotFoundException::new);
    }

    private List<TestStepJpaEntity> toStepEntities(TestCaseJpaEntity testCase, List<TestStep> steps) {
        if (steps == null) {
            return new ArrayList<>();
        }
        return steps.stream()
                .map(step -> {
                    TestStepJpaEntity entity = testStepMapper.toEntity(step);
                    entity.setTestCase(testCase);
                    return entity;
                })
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private List<TestCaseTagJpaEntity> toTagLinkEntities(TestCaseJpaEntity testCase, List<Tag> tags) {
        if (tags == null) {
            return new ArrayList<>();
        }
        return tags.stream()
                .map(tag -> {
                    TestCaseTagJpaEntity link = new TestCaseTagJpaEntity();
                    link.setTestCase(testCase);
                    link.setTag(tagMapper.toEntity(tag));
                    return link;
                })
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private TestCase toDomainWithTags(TestCaseJpaEntity entity) {
        TestCase testCase = testCaseMapper.toDomain(entity);
        List<Tag> tags = entity.getTagLinks() == null
                ? List.of()
                : entity.getTagLinks().stream()
                        .map(link -> tagMapper.toDomain(link.getTag()))
                        .toList();
        testCase.setTags(tags);
        return testCase;
    }
}
