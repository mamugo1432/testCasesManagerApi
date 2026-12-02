package es.test.manager.infraestructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import es.test.manager.domain.model.Priority;
import es.test.manager.domain.model.PriorityCount;
import es.test.manager.domain.model.ProjectStatisticsData;
import es.test.manager.domain.model.Status;
import es.test.manager.domain.model.TagCount;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Persistence adapter for the project statistics aggregates (RF-007 a RF-023, RF-030 a RF-032). */
@ExtendWith(MockitoExtension.class)
class ProjectStatisticsRepositoryAdapterTest {

    @Mock
    private TestCaseJpaRepository testCaseJpaRepository;

    @Mock
    private TestCaseTagJpaRepository testCaseTagJpaRepository;

    private ProjectStatisticsRepositoryAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ProjectStatisticsRepositoryAdapter(testCaseJpaRepository, testCaseTagJpaRepository);
    }

    @Test
    void composesTheProjectAggregates() {
        given(testCaseJpaRepository.countByProjectId(3L)).willReturn(10L);
        given(testCaseJpaRepository.countByProjectIdAndStatus(3L, Status.COMPLETED))
                .willReturn(4L);
        given(testCaseJpaRepository.countByProjectIdGroupedByPriority(3L))
                .willReturn(List.of(
                        new PriorityCountRow(Priority.HIGH, 5L),
                        new PriorityCountRow(Priority.MEDIUM, 3L),
                        new PriorityCountRow(Priority.LOW, 2L)));
        given(testCaseTagJpaRepository.countByProjectIdGroupedByTag(3L))
                .willReturn(List.of(
                        new TagCountRow(1L, "backend", 6L),
                        new TagCountRow(2L, "frontend", 4L),
                        new TagCountRow(3L, "Regresión", 5L)));

        ProjectStatisticsData data = adapter.findByProjectId(3L);

        assertThat(data.totalTestCases()).isEqualTo(10);
        assertThat(data.completedTestCases()).isEqualTo(4);
        assertThat(data.priorityCounts())
                .containsExactly(
                        new PriorityCount(Priority.HIGH, 5),
                        new PriorityCount(Priority.MEDIUM, 3),
                        new PriorityCount(Priority.LOW, 2));
        assertThat(data.tagCounts())
                .containsExactly(
                        new TagCount(1L, "backend", 6),
                        new TagCount(2L, "frontend", 4),
                        new TagCount(3L, "Regresión", 5));
        assertThat(data.tagCounts().stream().mapToLong(TagCount::count).sum()).isEqualTo(15);
    }

    @Test
    void queriesEveryAggregateWithTheReceivedProjectId() {
        given(testCaseJpaRepository.countByProjectId(3L)).willReturn(10L);
        given(testCaseJpaRepository.countByProjectIdAndStatus(3L, Status.COMPLETED))
                .willReturn(4L);
        given(testCaseJpaRepository.countByProjectIdGroupedByPriority(3L)).willReturn(List.of());
        given(testCaseTagJpaRepository.countByProjectIdGroupedByTag(3L)).willReturn(List.of());

        adapter.findByProjectId(3L);

        verify(testCaseJpaRepository).countByProjectId(3L);
        verify(testCaseJpaRepository).countByProjectIdAndStatus(3L, Status.COMPLETED);
        verify(testCaseJpaRepository).countByProjectIdGroupedByPriority(3L);
        verify(testCaseTagJpaRepository).countByProjectIdGroupedByTag(3L);
    }

    @Test
    void returnsAnEmptyAggregateWithoutExceptions() {
        given(testCaseJpaRepository.countByProjectId(3L)).willReturn(0L);
        given(testCaseJpaRepository.countByProjectIdAndStatus(3L, Status.COMPLETED))
                .willReturn(0L);
        given(testCaseJpaRepository.countByProjectIdGroupedByPriority(3L)).willReturn(List.of());
        given(testCaseTagJpaRepository.countByProjectIdGroupedByTag(3L)).willReturn(List.of());

        ProjectStatisticsData data = adapter.findByProjectId(3L);

        assertThat(data.totalTestCases()).isZero();
        assertThat(data.completedTestCases()).isZero();
        assertThat(data.priorityCounts()).isEmpty();
        assertThat(data.tagCounts()).isEmpty();
    }
}
