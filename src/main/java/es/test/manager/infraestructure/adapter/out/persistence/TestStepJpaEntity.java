package es.test.manager.infraestructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** JPA mapping of the ordered {@code test_steps} table (RF-013, RF-014, RF-049 a RF-057). */
@Entity
@Table(name = "test_steps")
@Getter
@Setter
@NoArgsConstructor
public class TestStepJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_case_id", nullable = false)
    private TestCaseJpaEntity testCase;

    @Column(nullable = false, length = 255)
    private String instruction;

    @Column(nullable = false)
    private Integer position;
}
