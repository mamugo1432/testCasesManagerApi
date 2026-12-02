package es.test.manager.application.mapper;

import es.test.manager.application.dto.statistics.PriorityDistributionResponse;
import es.test.manager.application.dto.statistics.ProjectStatisticsResponse;
import es.test.manager.application.dto.statistics.TagDistributionResponse;
import es.test.manager.domain.model.PriorityStatistics;
import es.test.manager.domain.model.ProjectStatistics;
import es.test.manager.domain.model.TagStatistics;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapping from the calculated statistics to the public response. It only renames the tag
 * identifier ({@code tagId} to {@code id}) and renders the priority enum as text; the formulas stay
 * in the domain calculator (RF-006, RF-024, RF-033).
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ProjectStatisticsDtoMapper {

    ProjectStatisticsResponse toResponse(ProjectStatistics statistics);

    PriorityDistributionResponse toPriorityResponse(PriorityStatistics priorityStatistics);

    @Mapping(target = "id", source = "tagId")
    TagDistributionResponse toTagResponse(TagStatistics tagStatistics);
}
