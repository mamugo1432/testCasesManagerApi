package es.test.manager.application.service;

import es.test.manager.application.dto.statistics.ProjectStatisticsResponse;
import es.test.manager.application.mapper.ProjectStatisticsDtoMapper;
import es.test.manager.domain.exception.ProjectNotFoundException;
import es.test.manager.domain.model.AuthenticatedUser;
import es.test.manager.domain.model.ProjectStatisticsData;
import es.test.manager.domain.port.in.GetProjectStatisticsUseCase;
import es.test.manager.domain.port.out.CurrentUserProvider;
import es.test.manager.domain.port.out.ProjectRepository;
import es.test.manager.domain.port.out.ProjectStatisticsRepository;
import es.test.manager.domain.service.StatisticsCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service implementing the project statistics use case. It only coordinates security,
 * project ownership, aggregate loading and mapping; the formulas live in the pure domain calculator
 * (RF-001 a RF-037).
 */
@Service
@RequiredArgsConstructor
public class ProjectStatisticsService implements GetProjectStatisticsUseCase {

    private final ProjectRepository projectRepository;
    private final ProjectStatisticsRepository projectStatisticsRepository;
    private final CurrentUserProvider currentUserProvider;
    private final ProjectStatisticsDtoMapper projectStatisticsDtoMapper;
    private final StatisticsCalculator statisticsCalculator = new StatisticsCalculator();

    /**
     * RF-002, RF-003, RF-006, RF-030 a RF-032. The user comes from the security context and the
     * project is resolved by id and owner, so a missing or foreign project produces the same 404.
     * Every aggregate is read inside one read-only transaction.
     */
    @Override
    @Transactional(readOnly = true)
    public ProjectStatisticsResponse get(Long projectId) {
        AuthenticatedUser user = currentUserProvider.getCurrentUser();
        projectRepository.findByIdAndUserId(projectId, user.getId()).orElseThrow(ProjectNotFoundException::new);
        ProjectStatisticsData data = projectStatisticsRepository.findByProjectId(projectId);
        return projectStatisticsDtoMapper.toResponse(statisticsCalculator.calculate(data));
    }
}
