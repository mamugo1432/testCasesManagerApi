package es.test.manager.infraestructure.adapter.out.persistence;

import es.test.manager.domain.model.Priority;
import es.test.manager.domain.model.Status;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * JPA mapping of the {@code test_cases} table. Relations live only in infrastructure; steps and tag
 * associations are lazy and orphan removal lets the adapter replace them, while deletion cascades
 * are executed by MySQL and are not declared here (RF-003, RF-007, RF-038, RF-046).
 */
@Entity
@Table(name = "test_cases")
@Getter
@Setter
@NoArgsConstructor
public class TestCaseJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(length = 255)
    private String description;

    @Column(name = "expected_result", length = 255)
    private String expectedResult;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "testCase", fetch = FetchType.LAZY, orphanRemoval = true, cascade = CascadeType.PERSIST)
    private List<TestStepJpaEntity> steps = new ArrayList<>();

    @OneToMany(mappedBy = "testCase", fetch = FetchType.LAZY, orphanRemoval = true, cascade = CascadeType.PERSIST)
    private List<TestCaseTagJpaEntity> tagLinks = new ArrayList<>();
}
