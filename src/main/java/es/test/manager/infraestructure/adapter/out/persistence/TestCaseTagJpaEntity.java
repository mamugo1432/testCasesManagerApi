package es.test.manager.infraestructure.adapter.out.persistence;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * JPA mapping of the {@code test_case_tags} join table. It uses an explicit entity with a composite
 * key instead of {@code @ManyToMany} so the adapter can replace orphan links and load tags in one
 * query per page (RF-039, RF-046, RF-065).
 */
@Entity
@Table(name = "test_case_tags")
@Getter
@Setter
@NoArgsConstructor
public class TestCaseTagJpaEntity {

    @EmbeddedId
    private TestCaseTagId id;

    @MapsId("testCaseId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_case_id", nullable = false)
    private TestCaseJpaEntity testCase;

    @MapsId("tagId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tag_id", nullable = false)
    private TagJpaEntity tag;
}
