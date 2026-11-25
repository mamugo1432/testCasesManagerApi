package es.test.manager.infraestructure.adapter.out.persistence;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for global tags, reused by normalized name (RF-058 a RF-066). */
public interface TagJpaRepository extends JpaRepository<TagJpaEntity, Long> {

    List<TagJpaEntity> findByNormalizedNameIn(Collection<String> normalizedNames);
}
