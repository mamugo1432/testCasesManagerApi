package es.test.manager.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import es.test.manager.application.dto.statistics.PriorityDistributionResponse;
import es.test.manager.application.dto.statistics.ProjectStatisticsResponse;
import es.test.manager.application.dto.statistics.TagDistributionResponse;
import es.test.manager.application.mapper.ProjectStatisticsDtoMapper;
import es.test.manager.domain.exception.ProjectNotFoundException;
import es.test.manager.domain.model.AuthenticatedUser;
import es.test.manager.domain.model.Priority;
import es.test.manager.domain.model.PriorityCount;
import es.test.manager.domain.model.Project;
import es.test.manager.domain.model.ProjectStatisticsData;
import es.test.manager.domain.model.Role;
import es.test.manager.domain.model.TagCount;
import es.test.manager.domain.port.out.CurrentUserProvider;
import es.test.manager.domain.port.out.ProjectRepository;
import es.test.manager.domain.port.out.ProjectStatisticsRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Behavior of the statistics application service (RF-002, RF-003, RF-006 a RF-023). */
@ExtendWith(MockitoExtension.class)
class ProjectStatisticsServiceTest {

    private static final AuthenticatedUser USER = new AuthenticatedUser(7L, "ana", "ana@example.com", Role.USER);

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectStatisticsRepository projectStatisticsRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    private ProjectStatisticsService projectStatisticsService;

    @BeforeEach
    void setUp() {
        projectStatisticsService = new ProjectStatisticsService(
                projectRepository,
                projectStatisticsRepository,
                currentUserProvider,
                Mappers.getMapper(ProjectStatisticsDtoMapper.class));
    }

    private static Project project(Long id, Long userId) {
        return Project.builder()
                .id(id)
                .userId(userId)
                .title("Proyecto")
                .createdAt(LocalDateTime.of(2026, 11, 20, 10, 0))
                .build();
    }

    private static ProjectStatisticsData data() {
        return new ProjectStatisticsData(
                10,
                4,
                List.of(
                        new PriorityCount(Priority.HIGH, 5),
                        new PriorityCount(Priority.MEDIUM, 3),
                        new PriorityCount(Priority.LOW, 2)),
                List.of(
                        new TagCount(1L, "backend", 6),
                        new TagCount(2L, "frontend", 4),
                        new TagCount(3L, "Regresión", 5)));
    }

    private void allowOwnedProject() {
        given(currentUserProvider.getCurrentUser()).willReturn(USER);
        given(projectRepository.findByIdAndUserId(3L, 7L)).willReturn(Optional.of(project(3L, 7L)));
        given(projectStatisticsRepository.findByProjectId(3L)).willReturn(data());
    }

    @Test
    void returnsTheStatisticsOfAProjectOwnedByTheCurrentUser() {
        allowOwnedProject();

        ProjectStatisticsResponse response = projectStatisticsService.get(3L);

        assertThat(response.totalTestCases()).isEqualTo(10);
        assertThat(response.completedTestCases()).isEqualTo(4);
        assertThat(response.pendingTestCases()).isEqualTo(6);
        assertThat(response.completedPercentage()).isEqualByComparingTo("40.00");
        assertThat(response.pendingPercentage()).isEqualByComparingTo("60.00");
        assertThat(response.totalTagAssignments()).isEqualTo(15);
        assertThat(response.priorityDistribution())
                .extracting(PriorityDistributionResponse::priority)
                .containsExactly("HIGH", "MEDIUM", "LOW");
        assertThat(response.tagDistribution())
                .extracting(TagDistributionResponse::name)
                .containsExactly("Regresión", "backend", "frontend");
    }

    @Test
    void takesTheUserFromTheProviderAndLooksTheProjectUpByOwner() {
        allowOwnedProject();

        projectStatisticsService.get(3L);

        verify(currentUserProvider).getCurrentUser();
        verify(projectRepository).findByIdAndUserId(3L, 7L);
        verify(projectStatisticsRepository).findByProjectId(3L);
    }

    @Test
    void doesNotWriteAnything() {
        allowOwnedProject();

        projectStatisticsService.get(3L);

        verify(projectRepository, never()).save(any(Project.class));
        verify(projectRepository, never()).deleteById(any());
    }

    @Test
    void throwsNotFoundForAProjectOwnedByAnotherUserAndDoesNotLoadAggregates() {
        given(currentUserProvider.getCurrentUser()).willReturn(USER);
        given(projectRepository.findByIdAndUserId(5L, 7L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> projectStatisticsService.get(5L))
                .isInstanceOf(ProjectNotFoundException.class)
                .hasMessage("Proyecto no encontrado");

        verify(projectRepository).findByIdAndUserId(5L, 7L);
        verifyNoInteractions(projectStatisticsRepository);
    }

    @Test
    void throwsTheSameNotFoundForAMissingProject() {
        given(currentUserProvider.getCurrentUser()).willReturn(USER);
        given(projectRepository.findByIdAndUserId(99L, 7L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> projectStatisticsService.get(99L))
                .isInstanceOf(ProjectNotFoundException.class)
                .hasMessage("Proyecto no encontrado");

        verifyNoInteractions(projectStatisticsRepository);
    }

    @Test
    void throwsNotFoundForAnAdminWhenTheProjectIsNotOwned() {
        AuthenticatedUser admin = new AuthenticatedUser(9L, "root", "root@example.com", Role.ADMIN);
        given(currentUserProvider.getCurrentUser()).willReturn(admin);
        given(projectRepository.findByIdAndUserId(5L, 9L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> projectStatisticsService.get(5L))
                .isInstanceOf(ProjectNotFoundException.class)
                .hasMessage("Proyecto no encontrado");

        verify(projectRepository).findByIdAndUserId(5L, 9L);
        verifyNoInteractions(projectStatisticsRepository);
    }

    @Test
    void returnsZeroedStatisticsForAnEmptyProject() {
        given(currentUserProvider.getCurrentUser()).willReturn(USER);
        given(projectRepository.findByIdAndUserId(3L, 7L)).willReturn(Optional.of(project(3L, 7L)));
        given(projectStatisticsRepository.findByProjectId(3L))
                .willReturn(new ProjectStatisticsData(0, 0, List.of(), List.of()));

        ProjectStatisticsResponse response = projectStatisticsService.get(3L);

        assertThat(response.totalTestCases()).isZero();
        assertThat(response.completedTestCases()).isZero();
        assertThat(response.pendingTestCases()).isZero();
        assertThat(response.completedPercentage()).isEqualByComparingTo("0.00");
        assertThat(response.pendingPercentage()).isEqualByComparingTo("0.00");
        assertThat(response.totalTagAssignments()).isZero();
        assertThat(response.priorityDistribution())
                .extracting(PriorityDistributionResponse::testCaseCount)
                .containsExactly(0L, 0L, 0L);
        assertThat(response.priorityDistribution())
                .allSatisfy(row -> assertThat(row.percentage()).isEqualByComparingTo("0.00"));
        assertThat(response.tagDistribution()).isEmpty();
    }
}
