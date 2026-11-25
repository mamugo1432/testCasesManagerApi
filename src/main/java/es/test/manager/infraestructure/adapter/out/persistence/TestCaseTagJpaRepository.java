package es.test.manager.infraestructure.adapter.out.persistence;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for the {@code test_case_tags} join table and its batched projection. */
public interface TestCaseTagJpaRepository extends JpaRepository<TestCaseTagJpaEntity, TestCaseTagId> {

    /**
     * Loads the tags of every test case of a page in one query, so the listing never triggers an
     * N+1 nor touches the lazy collections (RF-026, RF-063).
     */
    @Query(
            """
            select new es.test.manager.infraestructure.adapter.out.persistence.TestCaseTagRow(
                link.testCase.id, link.tag.id, link.tag.name)
            from TestCaseTagJpaEntity link
            where link.testCase.id in :testCaseIds
            """)
    List<TestCaseTagRow> findRowsByTestCaseIds(@Param("testCaseIds") Collection<Long> testCaseIds);
}
