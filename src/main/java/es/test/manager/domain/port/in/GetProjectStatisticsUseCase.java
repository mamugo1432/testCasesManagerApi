package es.test.manager.domain.port.in;

import es.test.manager.application.dto.statistics.ProjectStatisticsResponse;

/** Inbound port: statistics of one project owned by the current user (RF-001 a RF-037). */
public interface GetProjectStatisticsUseCase {

    ProjectStatisticsResponse get(Long projectId);
}
