package es.test.manager.infraestructure.adapter.out.persistence;

import es.test.manager.domain.model.PriorityCount;
import es.test.manager.domain.model.ProjectStatisticsData;
import es.test.manager.domain.model.Status;
import es.test.manager.domain.model.TagCount;
import es.test.manager.domain.port.out.ProjectStatisticsRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * JPA adapter implementing {@link ProjectStatisticsRepository}. It composes the raw aggregates from
 * aggregate queries filtered by {@code project_id}; the percentages are calculated later by the
 * domain calculator (RF-007 a RF-023, RF-030 a RF-032).
 */
@Repository
@RequiredArgsConstructor
public class ProjectStatisticsRepositoryAdapter implements ProjectStatisticsRepository {

    private final TestCaseJpaRepository testCaseJpaRepository;
    private final TestCaseTagJpaRepository testCaseTagJpaRepository;

    @Override
    @Transactional(readOnly = true)
    public ProjectStatisticsData findByProjectId(Long projectId) {
        long totalTestCases = testCaseJpaRepository.countByProjectId(projectId);
        long completedTestCases = testCaseJpaRepository.countByProjectIdAndStatus(projectId, Status.COMPLETED);

        List<PriorityCount> priorityCounts = testCaseJpaRepository
                .countByProjectIdGroupedByPriority(projectId)
                .stream()
                .map(row -> new PriorityCount(row.priority(), row.count()))
                .toList();

        List<TagCount> tagCounts = testCaseTagJpaRepository
                .countByProjectIdGroupedByTag(projectId)
                .stream()
                .map(row -> new TagCount(row.tagId(), row.name(), row.count()))
                .toList();

        return new ProjectStatisticsData(totalTestCases, completedTestCases, priorityCounts, tagCounts);
    }
}
