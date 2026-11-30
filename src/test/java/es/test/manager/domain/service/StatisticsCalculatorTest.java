package es.test.manager.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import es.test.manager.domain.model.ProjectStatistics;
import es.test.manager.domain.model.ProjectStatisticsData;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Progress metrics: completed and pending counts with complementary percentages (RF-007 a RF-012). */
class StatisticsCalculatorTest {

    private final StatisticsCalculator calculator = new StatisticsCalculator();

    @Test
    void calculatesCompletedAndPendingCounts() {
        ProjectStatistics result =
                calculator.calculate(new ProjectStatisticsData(10, 4, List.of(), List.of()));

        assertThat(result.totalTestCases()).isEqualTo(10);
        assertThat(result.completedTestCases()).isEqualTo(4);
        assertThat(result.pendingTestCases()).isEqualTo(6);
    }

    @Test
    void calculatesCompletedPercentageAndItsPendingComplement() {
        ProjectStatistics result =
                calculator.calculate(new ProjectStatisticsData(10, 4, List.of(), List.of()));

        assertThat(result.completedPercentage()).isEqualByComparingTo("40.00");
        assertThat(result.pendingPercentage()).isEqualByComparingTo("60.00");
    }

    @Test
    void roundsPercentagesHalfUpToTwoDecimals() {
        ProjectStatistics third =
                calculator.calculate(new ProjectStatisticsData(3, 1, List.of(), List.of()));
        assertThat(third.completedPercentage()).isEqualByComparingTo("33.33");
        assertThat(third.pendingPercentage()).isEqualByComparingTo("66.67");

        ProjectStatistics twoThirds =
                calculator.calculate(new ProjectStatisticsData(3, 2, List.of(), List.of()));
        assertThat(twoThirds.completedPercentage()).isEqualByComparingTo("66.67");
        assertThat(twoThirds.pendingPercentage()).isEqualByComparingTo("33.33");

        ProjectStatistics sixth =
                calculator.calculate(new ProjectStatisticsData(6, 1, List.of(), List.of()));
        assertThat(sixth.completedPercentage()).isEqualByComparingTo("16.67");
    }

    @Test
    void returnsZeroPercentagesForAnEmptyProject() {
        ProjectStatistics result =
                calculator.calculate(new ProjectStatisticsData(0, 0, List.of(), List.of()));

        assertThat(result.totalTestCases()).isZero();
        assertThat(result.completedTestCases()).isZero();
        assertThat(result.pendingTestCases()).isZero();
        assertThat(result.completedPercentage()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.pendingPercentage()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void handlesAllCompletedAndNoneCompleted() {
        ProjectStatistics all =
                calculator.calculate(new ProjectStatisticsData(4, 4, List.of(), List.of()));
        assertThat(all.completedPercentage()).isEqualByComparingTo("100.00");
        assertThat(all.pendingPercentage()).isEqualByComparingTo("0.00");

        ProjectStatistics none =
                calculator.calculate(new ProjectStatisticsData(4, 0, List.of(), List.of()));
        assertThat(none.completedPercentage()).isEqualByComparingTo("0.00");
        assertThat(none.pendingPercentage()).isEqualByComparingTo("100.00");
    }
}
