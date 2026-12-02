package es.test.manager.domain.port.out;

import es.test.manager.domain.model.ProjectStatisticsData;

/** Outbound port: raw aggregates of one project, filtered by {@code project_id} (RF-007 a RF-023). */
public interface ProjectStatisticsRepository {

    ProjectStatisticsData findByProjectId(Long projectId);
}
