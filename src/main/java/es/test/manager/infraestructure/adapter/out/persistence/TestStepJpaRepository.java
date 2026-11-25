package es.test.manager.infraestructure.adapter.out.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for the ordered steps of a test case (RF-029, RF-038, RF-051). */
public interface TestStepJpaRepository extends JpaRepository<TestStepJpaEntity, Long> {

    List<TestStepJpaEntity> findByTestCase_IdOrderByPositionAsc(Long testCaseId);
}
