package es.test.manager.domain.service;

import es.test.manager.domain.model.ProjectStatistics;
import es.test.manager.domain.model.ProjectStatisticsData;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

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

        return new ProjectStatistics(
                total,
                completed,
                pending,
                completedPercentage,
                pendingPercentage,
                List.of(),
                0L,
                List.of());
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
