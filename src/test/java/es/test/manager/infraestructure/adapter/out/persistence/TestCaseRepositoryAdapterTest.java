package es.test.manager.infraestructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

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
import org.mockito.InOrder;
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

    @Test
    void replaceChildrenUpdatesTheRowClearsTheCollectionsFlushesAndAddsTheNewOnes() {
        TestCaseJpaEntity entity = storedEntity();
        entity.setTitle("Título anterior");
        entity.setPriority(Priority.MEDIUM);
        entity.setStatus(Status.IN_PROGRESS);
        entity.setCreatedAt(LocalDateTime.of(2026, 11, 1, 9, 0));
        given(testCaseJpaRepository.findByIdAndProjectId(12L, 3L)).willReturn(Optional.of(entity));

        List<TestStepJpaEntity> stepsAtFlush = new ArrayList<>();
        List<TestCaseTagJpaEntity> linksAtFlush = new ArrayList<>();
        willAnswer(invocation -> {
                    stepsAtFlush.addAll(entity.getSteps());
                    linksAtFlush.addAll(entity.getTagLinks());
                    return null;
                })
                .given(testCaseJpaRepository)
                .flush();
        given(testCaseJpaRepository.saveAndFlush(any(TestCaseJpaEntity.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        TestCase updated = TestCase.builder()
                .id(12L)
                .projectId(3L)
                .createdAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .title("Título nuevo")
                .description("Descripción nueva")
                .expectedResult("Resultado nuevo")
                .priority(Priority.LOW)
                .status(Status.COMPLETED)
                .steps(List.of(
                        TestStep.builder().position(1).instruction("Uno").build(),
                        TestStep.builder().position(2).instruction("Dos").build()))
                .tags(List.of(tag(2L, "Nueva", "nueva")))
                .build();

        TestCase result = adapter.replaceChildren(updated);

        assertThat(stepsAtFlush).isEmpty();
        assertThat(linksAtFlush).isEmpty();

        InOrder inOrder = inOrder(testCaseJpaRepository);
        inOrder.verify(testCaseJpaRepository).flush();
        inOrder.verify(testCaseJpaRepository).saveAndFlush(any(TestCaseJpaEntity.class));
        verify(testStepJpaRepository).saveAll(any());
        verify(testCaseTagJpaRepository).saveAll(any());

        assertThat(entity.getTitle()).isEqualTo("Título nuevo");
        assertThat(entity.getDescription()).isEqualTo("Descripción nueva");
        assertThat(entity.getExpectedResult()).isEqualTo("Resultado nuevo");
        assertThat(entity.getPriority()).isEqualTo(Priority.LOW);
        assertThat(entity.getStatus()).isEqualTo(Status.COMPLETED);
        assertThat(entity.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 1, 9, 0));
        assertThat(entity.getProjectId()).isEqualTo(3L);
        assertThat(entity.getSteps())
                .extracting(TestStepJpaEntity::getInstruction)
                .containsExactly("Uno", "Dos");
        assertThat(entity.getSteps()).extracting(TestStepJpaEntity::getPosition).containsExactly(1, 2);
        assertThat(entity.getSteps())
                .allSatisfy(step -> assertThat(step.getTestCase()).isSameAs(entity));
        assertThat(entity.getTagLinks()).singleElement().satisfies(link -> {
            assertThat(link.getTag().getId()).isEqualTo(2L);
            assertThat(link.getTag().getName()).isEqualTo("Nueva");
            assertThat(link.getTestCase()).isSameAs(entity);
        });

        assertThat(result.getTitle()).isEqualTo("Título nuevo");
        assertThat(result.getStatus()).isEqualTo(Status.COMPLETED);
        assertThat(result.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 1, 9, 0));
        assertThat(result.getSteps()).extracting(TestStep::getInstruction).containsExactly("Uno", "Dos");
        assertThat(result.getTags()).extracting(Tag::getName).containsExactly("Nueva");
    }

    @Test
    void replaceChildrenDoesNotChangeTheProjectOrTheCreationDate() {
        TestCaseJpaEntity entity = storedEntity();
        given(testCaseJpaRepository.findByIdAndProjectId(12L, 3L)).willReturn(Optional.of(entity));
        given(testCaseJpaRepository.saveAndFlush(any(TestCaseJpaEntity.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        TestCase updated = TestCase.builder()
                .id(12L)
                .projectId(3L)
                .createdAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .title("Título nuevo")
                .priority(Priority.HIGH)
                .status(Status.IN_PROGRESS)
                .steps(List.of(TestStep.builder().position(1).instruction("Uno").build()))
                .build();

        adapter.replaceChildren(updated);

        assertThat(entity.getProjectId()).isEqualTo(3L);
        assertThat(entity.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 17, 10, 30));
    }

    @Test
    void updateStatusChangesOnlyTheStatus() {
        TestCaseJpaEntity entity = storedEntity();
        entity.setStatus(Status.IN_PROGRESS);
        given(testCaseJpaRepository.findByIdAndProjectId(12L, 3L)).willReturn(Optional.of(entity));
        given(testCaseJpaRepository.saveAndFlush(any(TestCaseJpaEntity.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        TestCase result = adapter.updateStatus(TestCase.builder()
                .id(12L)
                .projectId(3L)
                .status(Status.COMPLETED)
                .build());

        assertThat(entity.getStatus()).isEqualTo(Status.COMPLETED);
        assertThat(entity.getSteps()).hasSize(1);
        assertThat(entity.getTagLinks()).hasSize(1);
        assertThat(result.getStatus()).isEqualTo(Status.COMPLETED);
        assertThat(result.getSteps()).extracting(TestStep::getInstruction).containsExactly("Abrir login");
        verifyNoInteractions(testStepJpaRepository, testCaseTagJpaRepository);
    }

    @Test
    void replaceTagsClearsTheLinksFlushesAndAddsTheNewOnes() {
        TestCaseJpaEntity entity = storedEntity();
        given(testCaseJpaRepository.findByIdAndProjectId(12L, 3L)).willReturn(Optional.of(entity));
        List<TestCaseTagJpaEntity> linksAtFlush = new ArrayList<>();
        willAnswer(invocation -> {
                    linksAtFlush.addAll(entity.getTagLinks());
                    return null;
                })
                .given(testCaseJpaRepository)
                .flush();

        TestCase result = adapter.replaceTags(TestCase.builder()
                .id(12L)
                .projectId(3L)
                .tags(List.of(tag(2L, "Nueva", "nueva")))
                .build());

        assertThat(linksAtFlush).isEmpty();
        verify(testCaseTagJpaRepository).saveAll(any());
        assertThat(entity.getTagLinks()).singleElement().satisfies(link -> {
            assertThat(link.getTag().getId()).isEqualTo(2L);
            assertThat(link.getTag().getName()).isEqualTo("Nueva");
            assertThat(link.getTestCase()).isSameAs(entity);
        });
        assertThat(entity.getSteps()).hasSize(1);
        assertThat(result.getTags()).extracting(Tag::getName).containsExactly("Nueva");
        verifyNoInteractions(testStepJpaRepository);
    }

    @Test
    void replaceStepsClearsTheStepsFlushesAndAddsTheNewOnes() {
        TestCaseJpaEntity entity = storedEntity();
        given(testCaseJpaRepository.findByIdAndProjectId(12L, 3L)).willReturn(Optional.of(entity));
        List<TestStepJpaEntity> stepsAtFlush = new ArrayList<>();
        willAnswer(invocation -> {
                    stepsAtFlush.addAll(entity.getSteps());
                    return null;
                })
                .given(testCaseJpaRepository)
                .flush();

        TestCase result = adapter.replaceSteps(TestCase.builder()
                .id(12L)
                .projectId(3L)
                .steps(List.of(
                        TestStep.builder().position(1).instruction("Uno").build(),
                        TestStep.builder().position(2).instruction("Dos").build()))
                .build());

        assertThat(stepsAtFlush).isEmpty();
        assertThat(entity.getSteps())
                .extracting(TestStepJpaEntity::getInstruction)
                .containsExactly("Uno", "Dos");
        assertThat(entity.getSteps()).extracting(TestStepJpaEntity::getPosition).containsExactly(1, 2);
        assertThat(entity.getTagLinks()).hasSize(1);
        assertThat(result.getSteps()).extracting(TestStep::getInstruction).containsExactly("Uno", "Dos");
        verify(testStepJpaRepository).saveAll(any());
        verifyNoInteractions(testCaseTagJpaRepository);
    }

    @Test
    void deleteByIdDeletesOnlyTheTestCaseRow() {
        adapter.deleteById(12L);

        verify(testCaseJpaRepository).deleteById(12L);
        verifyNoMoreInteractions(testCaseJpaRepository);
        verifyNoInteractions(testStepJpaRepository, testCaseTagJpaRepository);
    }
}
