package es.test.manager.infraestructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import es.test.manager.domain.model.PageResult;
import es.test.manager.domain.model.Priority;
import es.test.manager.domain.model.Status;
import es.test.manager.domain.model.Tag;
import es.test.manager.domain.model.TestCase;
import es.test.manager.domain.model.TestStep;
import es.test.manager.infraestructure.mapper.TagMapper;
import es.test.manager.infraestructure.mapper.TestCaseMapper;
import es.test.manager.infraestructure.mapper.TestStepMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

/** Persistence adapter for creating and reading a test case with its children (RF-007 a RF-031). */
@ExtendWith(MockitoExtension.class)
class TestCaseRepositoryAdapterTest {

    @Mock
    private TestCaseJpaRepository testCaseJpaRepository;

    @Mock
    private TestStepJpaRepository testStepJpaRepository;

    @Mock
    private TestCaseTagJpaRepository testCaseTagJpaRepository;

    private TestCaseRepositoryAdapter adapter;

    @BeforeEach
    void setUp() {
        TestCaseMapper testCaseMapper = Mappers.getMapper(TestCaseMapper.class);
        ReflectionTestUtils.setField(testCaseMapper, "testStepMapper", Mappers.getMapper(TestStepMapper.class));
        adapter = new TestCaseRepositoryAdapter(
                testCaseJpaRepository,
                testStepJpaRepository,
                testCaseTagJpaRepository,
                testCaseMapper,
                Mappers.getMapper(TestStepMapper.class),
                Mappers.getMapper(TagMapper.class));
    }

    private static Tag tag(long id, String name, String normalizedName) {
        return Tag.builder().id(id).name(name).normalizedName(normalizedName).build();
    }

    private static TestCase newTestCase() {
        return TestCase.builder()
                .projectId(3L)
                .title("Login válido")
                .description("Comprobar el acceso")
                .expectedResult("El usuario accede")
                .priority(Priority.HIGH)
                .status(Status.IN_PROGRESS)
                .createdAt(LocalDateTime.of(2026, 11, 17, 10, 30))
                .steps(List.of(
                        TestStep.builder()
                                .position(1)
                                .instruction("Abrir login")
                                .build(),
                        TestStep.builder()
                                .position(2)
                                .instruction("Pulsar Entrar")
                                .build()))
                .tags(List.of(tag(1L, "Funcional", "funcional")))
                .build();
    }

    private static TestCaseJpaEntity storedEntity() {
        TestCaseJpaEntity entity = new TestCaseJpaEntity();
        entity.setId(12L);
        entity.setProjectId(3L);
        entity.setTitle("Login válido");
        entity.setDescription("Comprobar el acceso");
        entity.setExpectedResult("El usuario accede");
        entity.setPriority(Priority.HIGH);
        entity.setStatus(Status.COMPLETED);
        entity.setCreatedAt(LocalDateTime.of(2026, 11, 17, 10, 30));

        TestStepJpaEntity step = new TestStepJpaEntity();
        step.setId(100L);
        step.setTestCase(entity);
        step.setInstruction("Abrir login");
        step.setPosition(1);

        TagJpaEntity tag = new TagJpaEntity();
        tag.setId(1L);
        tag.setName("Funcional");
        tag.setNormalizedName("funcional");

        TestCaseTagJpaEntity link = new TestCaseTagJpaEntity();
        link.setId(new TestCaseTagId(12L, 1L));
        link.setTestCase(entity);
        link.setTag(tag);

        entity.setSteps(new ArrayList<>(List.of(step)));
        entity.setTagLinks(new ArrayList<>(List.of(link)));
        return entity;
    }

    @Test
    void saveStoresTheTestCaseWithItsStepsAndTagLinks() {
        given(testCaseJpaRepository.saveAndFlush(any(TestCaseJpaEntity.class))).willAnswer(invocation -> {
            TestCaseJpaEntity entity = invocation.getArgument(0);
            entity.setId(12L);
            return entity;
        });

        TestCase saved = adapter.save(newTestCase());

        ArgumentCaptor<TestCaseJpaEntity> captor = ArgumentCaptor.forClass(TestCaseJpaEntity.class);
        verify(testCaseJpaRepository).saveAndFlush(captor.capture());
        TestCaseJpaEntity entity = captor.getValue();
        assertThat(entity.getId()).isEqualTo(12L);
        assertThat(entity.getProjectId()).isEqualTo(3L);
        assertThat(entity.getTitle()).isEqualTo("Login válido");
        assertThat(entity.getStatus()).isEqualTo(Status.IN_PROGRESS);
        assertThat(entity.getSteps())
                .extracting(TestStepJpaEntity::getInstruction)
                .containsExactly("Abrir login", "Pulsar Entrar");
        assertThat(entity.getSteps()).extracting(TestStepJpaEntity::getPosition).containsExactly(1, 2);
        assertThat(entity.getSteps())
                .allSatisfy(step -> assertThat(step.getTestCase()).isSameAs(entity));
        assertThat(entity.getTagLinks()).singleElement().satisfies(link -> {
            assertThat(link.getTestCase()).isSameAs(entity);
            assertThat(link.getTag().getId()).isEqualTo(1L);
            assertThat(link.getTag().getName()).isEqualTo("Funcional");
        });

        assertThat(saved.getId()).isEqualTo(12L);
        assertThat(saved.getSteps())
                .extracting(TestStep::getInstruction)
                .containsExactly("Abrir login", "Pulsar Entrar");
        assertThat(saved.getTags()).extracting(Tag::getName).containsExactly("Funcional");
    }

    @Test
    void findByIdAndProjectIdComposesTheStepsAndTagsOfTheDetail() {
        given(testCaseJpaRepository.findByIdAndProjectId(12L, 3L)).willReturn(Optional.of(storedEntity()));

        Optional<TestCase> found = adapter.findByIdAndProjectId(12L, 3L);

        assertThat(found).isPresent();
        TestCase testCase = found.get();
        assertThat(testCase.getId()).isEqualTo(12L);
        assertThat(testCase.getProjectId()).isEqualTo(3L);
        assertThat(testCase.getTitle()).isEqualTo("Login válido");
        assertThat(testCase.getExpectedResult()).isEqualTo("El usuario accede");
        assertThat(testCase.getPriority()).isEqualTo(Priority.HIGH);
        assertThat(testCase.getStatus()).isEqualTo(Status.COMPLETED);
        assertThat(testCase.getSteps()).extracting(TestStep::getInstruction).containsExactly("Abrir login");
        assertThat(testCase.getSteps().getFirst().getTestCaseId()).isEqualTo(12L);
        assertThat(testCase.getTags()).singleElement().satisfies(tag -> {
            assertThat(tag.getId()).isEqualTo(1L);
            assertThat(tag.getName()).isEqualTo("Funcional");
            assertThat(tag.getNormalizedName()).isEqualTo("funcional");
        });
    }

    @Test
    void findByIdAndProjectIdReturnsEmptyWhenTheTestCaseIsNotInTheProject() {
        given(testCaseJpaRepository.findByIdAndProjectId(12L, 99L)).willReturn(Optional.empty());

        assertThat(adapter.findByIdAndProjectId(12L, 99L)).isEmpty();
    }

    private static TestCaseJpaEntity summaryEntity(long id, String title, LocalDateTime createdAt) {
        TestCaseJpaEntity entity = new TestCaseJpaEntity();
        entity.setId(id);
        entity.setProjectId(3L);
        entity.setTitle(title);
        entity.setPriority(Priority.HIGH);
        entity.setStatus(Status.IN_PROGRESS);
        entity.setCreatedAt(createdAt);
        entity.setSteps(null);
        entity.setTagLinks(null);
        return entity;
    }

    @Test
    void findPageByProjectIdUsesTheRequestedPageAndTheFixedSizeWithDescendingOrder() {
        Page<TestCaseJpaEntity> page = new PageImpl<>(
                List.of(
                        summaryEntity(12L, "Primero", LocalDateTime.of(2026, 11, 17, 10, 0)),
                        summaryEntity(11L, "Segundo", LocalDateTime.of(2026, 11, 16, 10, 0))),
                PageRequest.of(2, 15),
                32);
        given(testCaseJpaRepository.findByProjectId(eq(3L), any(Pageable.class)))
                .willReturn(page);
        given(testCaseTagJpaRepository.findRowsByTestCaseIds(List.of(12L, 11L))).willReturn(List.of());

        adapter.findPageByProjectId(3L, 2, 15);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(testCaseJpaRepository).findByProjectId(eq(3L), captor.capture());
        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(15);
        assertThat(pageable.getSort().getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(pageable.getSort().getOrderFor("id").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void findPageByProjectIdLoadsTheTagsOfTheWholePageInOneQuery() {
        Page<TestCaseJpaEntity> page = new PageImpl<>(
                List.of(
                        summaryEntity(12L, "Primero", LocalDateTime.of(2026, 11, 17, 10, 0)),
                        summaryEntity(11L, "Segundo", LocalDateTime.of(2026, 11, 16, 10, 0))),
                PageRequest.of(0, 15),
                2);
        given(testCaseJpaRepository.findByProjectId(eq(3L), any(Pageable.class)))
                .willReturn(page);
        given(testCaseTagJpaRepository.findRowsByTestCaseIds(List.of(12L, 11L)))
                .willReturn(
                        List.of(new TestCaseTagRow(12L, 1L, "Funcional"), new TestCaseTagRow(11L, 2L, "Regresión")));

        PageResult<TestCase> result = adapter.findPageByProjectId(3L, 0, 15);

        assertThat(result.getContent()).extracting(TestCase::getId).containsExactly(12L, 11L);
        assertThat(result.getContent().get(0).getTags())
                .extracting(Tag::getName)
                .containsExactly("Funcional");
        assertThat(result.getContent().get(1).getTags())
                .extracting(Tag::getName)
                .containsExactly("Regresión");
        verify(testCaseTagJpaRepository).findRowsByTestCaseIds(List.of(12L, 11L));
        verifyNoInteractions(testStepJpaRepository);
    }

    @Test
    void findPageByProjectIdDoesNotQueryTagsForAnEmptyPageAndKeepsTheTotals() {
        Page<TestCaseJpaEntity> page = new PageImpl<>(List.of(), PageRequest.of(9, 15), 16);
        given(testCaseJpaRepository.findByProjectId(eq(3L), any(Pageable.class)))
                .willReturn(page);

        PageResult<TestCase> result = adapter.findPageByProjectId(3L, 9, 15);

        assertThat(result.getContent()).isEmpty();
        assertThat(result.getPage()).isEqualTo(9);
        assertThat(result.getSize()).isEqualTo(15);
        assertThat(result.getTotalElements()).isEqualTo(16);
        assertThat(result.getTotalPages()).isEqualTo(2);
        verify(testCaseTagJpaRepository, never()).findRowsByTestCaseIds(any());
        verifyNoInteractions(testStepJpaRepository);
    }

    @Test
    void findPageByProjectIdReturnsTheTotalsDeliveredBySpringData() {
        Page<TestCaseJpaEntity> page = new PageImpl<>(
                List.of(summaryEntity(12L, "Primero", LocalDateTime.of(2026, 11, 17, 10, 0))),
                PageRequest.of(0, 15),
                1);
        given(testCaseJpaRepository.findByProjectId(eq(3L), any(Pageable.class)))
                .willReturn(page);
        given(testCaseTagJpaRepository.findRowsByTestCaseIds(List.of(12L))).willReturn(List.of());

        PageResult<TestCase> result = adapter.findPageByProjectId(3L, 0, 15);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getPage()).isZero();
        assertThat(result.getSize()).isEqualTo(15);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getTotalPages()).isEqualTo(1);
    }
}
