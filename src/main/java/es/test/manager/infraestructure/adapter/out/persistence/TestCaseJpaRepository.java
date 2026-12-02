package es.test.manager.infraestructure.adapter.out.persistence;

import es.test.manager.domain.model.Status;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link TestCaseJpaEntity}; every lookup is scoped by project. */
public interface TestCaseJpaRepository extends JpaRepository<TestCaseJpaEntity, Long> {

    Optional<TestCaseJpaEntity> findByIdAndProjectId(Long id, Long projectId);

    Page<TestCaseJpaEntity> findByProjectId(Long projectId, Pageable pageable);

    long countByProjectId(Long projectId);

    long countByProjectIdAndStatus(Long projectId, Status status);

    /**
     * Counts the project test cases grouped by priority. The aggregate is filtered by {@code
     * project_id} and never loads the rows (RF-013 a RF-018, RF-030 a RF-032).
     */
    @Query(
            """
            select new es.test.manager.infraestructure.adapter.out.persistence.PriorityCountRow(
                testCase.priority, count(testCase))
            from TestCaseJpaEntity testCase
            where testCase.projectId = :projectId
            group by testCase.priority
            """)
    List<PriorityCountRow> countByProjectIdGroupedByPriority(@Param("projectId") Long projectId);
}
