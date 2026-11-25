package es.test.manager.infraestructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Composite key of {@code test_case_tags} (RF-039, RF-046, RF-065). */
@Embeddable
@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
public class TestCaseTagId implements Serializable {

    @Column(name = "test_case_id")
    private Long testCaseId;

    @Column(name = "tag_id")
    private Long tagId;
}
