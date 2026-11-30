package es.test.manager.domain.service;

import es.test.manager.domain.model.Priority;
import es.test.manager.domain.model.PriorityCount;
import es.test.manager.domain.model.PriorityStatistics;
import es.test.manager.domain.model.ProjectStatistics;
import es.test.manager.domain.model.ProjectStatisticsData;
import es.test.manager.domain.model.TagCount;
import es.test.manager.domain.model.TagStatistics;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Pure domain service that turns the raw aggregates of a project into its statistics. Percentages
 * are rounded to two decimals with {@link RoundingMode#HALF_UP} and are never persisted (RF-007 a
 * RF-033).
 */
public class StatisticsCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final int SCALE = 2;

    /** Calculates every metric from one consistent snapshot of the project aggregates. */
    public ProjectStatistics calculate(ProjectStatisticsData data) {
        long total = data.totalTestCases();
        long completed = data.completedTestCases();
        long pending = total - completed;
        BigDecimal completedPercentage = percentage(completed, total);
        BigDecimal pendingPercentage = total == 0
                ? percentage(0, 0)
                : HUNDRED.setScale(SCALE, RoundingMode.HALF_UP).subtract(completedPercentage);
        long totalTagAssignments = total == 0
                ? 0L
                : data.tagCounts().stream().mapToLong(TagCount::count).sum();

        return new ProjectStatistics(
                total,
                completed,
                pending,
                completedPercentage,
                pendingPercentage,
                priorityDistribution(data.priorityCounts(), total),
                totalTagAssignments,
                tagDistribution(data.tagCounts(), total, totalTagAssignments));
    }

    private List<PriorityStatistics> priorityDistribution(List<PriorityCount> counts, long total) {
        Map<Priority, Long> countsByPriority = new EnumMap<>(Priority.class);
        for (PriorityCount count : counts) {
            countsByPriority.merge(count.priority(), count.count(), Long::sum);
        }
        return Arrays.stream(Priority.values())
                .map(priority -> {
                    long count = countsByPriority.getOrDefault(priority, 0L);
                    return new PriorityStatistics(priority, count, percentage(count, total));
                })
                .toList();
    }

    private List<TagStatistics> tagDistribution(List<TagCount> counts, long total, long totalTagAssignments) {
        if (total == 0 || totalTagAssignments == 0) {
            return List.of();
        }
        return counts.stream()
                .filter(count -> count.count() > 0)
                .map(count -> new TagStatistics(
                        count.tagId(),
                        count.name(),
                        count.count(),
                        percentage(count.count(), total),
                        percentage(count.count(), totalTagAssignments)))
                .sorted(Comparator.comparing(TagStatistics::name).thenComparing(TagStatistics::tagId))
                .toList();
    }

    private BigDecimal percentage(long part, long total) {
        if (total == 0) {
            return BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(part)
                .multiply(HUNDRED)
                .divide(BigDecimal.valueOf(total), SCALE, RoundingMode.HALF_UP);
    }
}
