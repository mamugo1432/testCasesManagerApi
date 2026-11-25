package es.test.manager.infraestructure.adapter.out.persistence;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link TestCaseJpaEntity}; every lookup is scoped by project. */
public interface TestCaseJpaRepository extends JpaRepository<TestCaseJpaEntity, Long> {

    Optional<TestCaseJpaEntity> findByIdAndProjectId(Long id, Long projectId);

    Page<TestCaseJpaEntity> findByProjectId(Long projectId, Pageable pageable);
}
