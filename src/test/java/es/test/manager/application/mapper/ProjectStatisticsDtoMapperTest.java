package es.test.manager.application.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import es.test.manager.application.dto.statistics.PriorityDistributionResponse;
import es.test.manager.application.dto.statistics.ProjectStatisticsResponse;
import es.test.manager.application.dto.statistics.TagDistributionResponse;
import es.test.manager.domain.model.Priority;
import es.test.manager.domain.model.PriorityStatistics;
import es.test.manager.domain.model.ProjectStatistics;
import es.test.manager.domain.model.TagStatistics;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

/** MapStruct mapping from the statistics domain result to its response DTOs (RF-006, RF-024, RF-033). */
class ProjectStatisticsDtoMapperTest {

    private final ProjectStatisticsDtoMapper mapper = Mappers.getMapper(ProjectStatisticsDtoMapper.class);

    private static ProjectStatistics statistics() {
        return new ProjectStatistics(
                10,
                4,
                6,
                new BigDecimal("40.00"),
                new BigDecimal("60.00"),
                List.of(
                        new PriorityStatistics(Priority.HIGH, 5, new BigDecimal("50.00")),
                        new PriorityStatistics(Priority.MEDIUM, 3, new BigDecimal("30.00")),
                        new PriorityStatistics(Priority.LOW, 2, new BigDecimal("20.00"))),
                15,
                List.of(
                        new TagStatistics(1L, "backend", 6, new BigDecimal("60.00"), new BigDecimal("40.00")),
                        new TagStatistics(2L, "frontend", 4, new BigDecimal("40.00"), new BigDecimal("26.67"))));
    }

    @Test
    void mapsEveryResponseField() {
        ProjectStatisticsResponse response = mapper.toResponse(statistics());

        assertThat(response.totalTestCases()).isEqualTo(10);
        assertThat(response.completedTestCases()).isEqualTo(4);
        assertThat(response.pendingTestCases()).isEqualTo(6);
        assertThat(response.completedPercentage()).isEqualByComparingTo("40.00");
        assertThat(response.pendingPercentage()).isEqualByComparingTo("60.00");
        assertThat(response.totalTagAssignments()).isEqualTo(15);
        assertThat(response.priorityDistribution()).hasSize(3);
        assertThat(response.tagDistribution()).hasSize(2);
    }

    @Test
    void mapsPriorityEnumToUppercaseText() {
        ProjectStatisticsResponse response = mapper.toResponse(statistics());

        assertThat(response.priorityDistribution())
                .extracting(PriorityDistributionResponse::priority)
                .containsExactly("HIGH", "MEDIUM", "LOW");
        assertThat(response.priorityDistribution())
                .extracting(PriorityDistributionResponse::testCaseCount)
                .containsExactly(5L, 3L, 2L);
        assertThat(response.priorityDistribution())
                .extracting(PriorityDistributionResponse::percentage)
                .allSatisfy(percentage -> assertThat(percentage).isInstanceOf(BigDecimal.class));
    }

    @Test
    void mapsTagIdToTheIdField() {
        ProjectStatisticsResponse response = mapper.toResponse(statistics());

        assertThat(response.tagDistribution())
                .containsExactly(
                        new TagDistributionResponse(
                                1L, "backend", 6, new BigDecimal("60.00"), new BigDecimal("40.00")),
                        new TagDistributionResponse(
                                2L, "frontend", 4, new BigDecimal("40.00"), new BigDecimal("26.67")));
        assertThat(response.tagDistribution())
                .extracting(TagDistributionResponse::testCasePercentage)
                .allSatisfy(percentage -> assertThat(percentage).isInstanceOf(BigDecimal.class));
    }

    @Test
    void mapsEmptyListsAsEmptyLists() {
        ProjectStatistics empty = new ProjectStatistics(
                0,
                0,
                0,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                List.of(),
                0,
                List.of());

        ProjectStatisticsResponse response = mapper.toResponse(empty);

        assertThat(response.priorityDistribution()).isEmpty();
        assertThat(response.tagDistribution()).isEmpty();
    }

    @Test
    void doesNotExposeUserIdOrNormalizedName() {
        Set<String> responseComponents = Arrays.stream(ProjectStatisticsResponse.class.getRecordComponents())
                .map(component -> component.getName())
                .collect(Collectors.toSet());
        Set<String> tagComponents = Arrays.stream(TagDistributionResponse.class.getRecordComponents())
                .map(component -> component.getName())
                .collect(Collectors.toSet());

        assertThat(responseComponents).doesNotContain("userId");
        assertThat(tagComponents).doesNotContain("normalizedName", "tagId");
        assertThat(tagComponents).contains("id", "name");
    }
}
