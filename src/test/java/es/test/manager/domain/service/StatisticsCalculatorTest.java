package es.test.manager.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import es.test.manager.domain.model.Priority;
import es.test.manager.domain.model.PriorityCount;
import es.test.manager.domain.model.PriorityStatistics;
import es.test.manager.domain.model.ProjectStatistics;
import es.test.manager.domain.model.ProjectStatisticsData;
import es.test.manager.domain.model.TagCount;
import es.test.manager.domain.model.TagStatistics;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Progress metrics: completed and pending counts with complementary percentages (RF-007 a RF-012). */
class StatisticsCalculatorTest {

    private final StatisticsCalculator calculator = new StatisticsCalculator();

    @Test
    void calculatesCompletedAndPendingCounts() {
        ProjectStatistics result = calculator.calculate(new ProjectStatisticsData(10, 4, List.of(), List.of()));

        assertThat(result.totalTestCases()).isEqualTo(10);
        assertThat(result.completedTestCases()).isEqualTo(4);
        assertThat(result.pendingTestCases()).isEqualTo(6);
    }

    @Test
    void calculatesCompletedPercentageAndItsPendingComplement() {
        ProjectStatistics result = calculator.calculate(new ProjectStatisticsData(10, 4, List.of(), List.of()));

        assertThat(result.completedPercentage()).isEqualByComparingTo("40.00");
        assertThat(result.pendingPercentage()).isEqualByComparingTo("60.00");
    }

    @Test
    void roundsPercentagesHalfUpToTwoDecimals() {
        ProjectStatistics third = calculator.calculate(new ProjectStatisticsData(3, 1, List.of(), List.of()));
        assertThat(third.completedPercentage()).isEqualByComparingTo("33.33");
        assertThat(third.pendingPercentage()).isEqualByComparingTo("66.67");

        ProjectStatistics twoThirds = calculator.calculate(new ProjectStatisticsData(3, 2, List.of(), List.of()));
        assertThat(twoThirds.completedPercentage()).isEqualByComparingTo("66.67");
        assertThat(twoThirds.pendingPercentage()).isEqualByComparingTo("33.33");

        ProjectStatistics sixth = calculator.calculate(new ProjectStatisticsData(6, 1, List.of(), List.of()));
        assertThat(sixth.completedPercentage()).isEqualByComparingTo("16.67");
    }

    @Test
    void returnsZeroPercentagesForAnEmptyProject() {
        ProjectStatistics result = calculator.calculate(new ProjectStatisticsData(0, 0, List.of(), List.of()));

        assertThat(result.totalTestCases()).isZero();
        assertThat(result.completedTestCases()).isZero();
        assertThat(result.pendingTestCases()).isZero();
        assertThat(result.completedPercentage()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.pendingPercentage()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void handlesAllCompletedAndNoneCompleted() {
        ProjectStatistics all = calculator.calculate(new ProjectStatisticsData(4, 4, List.of(), List.of()));
        assertThat(all.completedPercentage()).isEqualByComparingTo("100.00");
        assertThat(all.pendingPercentage()).isEqualByComparingTo("0.00");

        ProjectStatistics none = calculator.calculate(new ProjectStatisticsData(4, 0, List.of(), List.of()));
        assertThat(none.completedPercentage()).isEqualByComparingTo("0.00");
        assertThat(none.pendingPercentage()).isEqualByComparingTo("100.00");
    }

    @Test
    void distributesPrioritiesInEnumOrderIncludingMissingOnes() {
        ProjectStatistics result = calculator.calculate(new ProjectStatisticsData(
                10, 4, List.of(new PriorityCount(Priority.HIGH, 5), new PriorityCount(Priority.MEDIUM, 3)), List.of()));

        List<PriorityStatistics> distribution = result.priorityDistribution();

        assertThat(distribution).hasSize(3);
        assertThat(distribution)
                .extracting(PriorityStatistics::priority)
                .containsExactly(Priority.HIGH, Priority.MEDIUM, Priority.LOW);
        assertThat(distribution).extracting(PriorityStatistics::testCaseCount).containsExactly(5L, 3L, 0L);
        assertThat(distribution.get(0).percentage()).isEqualByComparingTo("50.00");
        assertThat(distribution.get(1).percentage()).isEqualByComparingTo("30.00");
        assertThat(distribution.get(2).percentage()).isEqualByComparingTo("0.00");
    }

    @Test
    void returnsThreeZeroPrioritiesForAnEmptyProject() {
        ProjectStatistics result = calculator.calculate(new ProjectStatisticsData(0, 0, List.of(), List.of()));

        assertThat(result.priorityDistribution()).hasSize(3);
        assertThat(result.priorityDistribution())
                .extracting(PriorityStatistics::testCaseCount)
                .containsExactly(0L, 0L, 0L);
        assertThat(result.priorityDistribution())
                .allSatisfy(row -> assertThat(row.percentage()).isEqualByComparingTo(BigDecimal.ZERO));
    }

    @Test
    void roundsPriorityPercentagesHalfUp() {
        ProjectStatistics result = calculator.calculate(new ProjectStatisticsData(
                3,
                0,
                List.of(
                        new PriorityCount(Priority.HIGH, 1),
                        new PriorityCount(Priority.MEDIUM, 1),
                        new PriorityCount(Priority.LOW, 1)),
                List.of()));

        assertThat(result.priorityDistribution())
                .extracting(PriorityStatistics::percentage)
                .allSatisfy(row -> assertThat(row).isEqualByComparingTo("33.33"));
    }

    @Test
    void calculatesBothTagPercentagesAndTotalAssignments() {
        ProjectStatistics result = calculator.calculate(new ProjectStatisticsData(
                10,
                4,
                List.of(),
                List.of(
                        new TagCount(1L, "backend", 6),
                        new TagCount(2L, "frontend", 4),
                        new TagCount(3L, "Regresión", 5))));

        assertThat(result.totalTagAssignments()).isEqualTo(15);
        assertThat(result.tagDistribution()).hasSize(3);

        TagStatistics backend = tag(result, 1L);
        assertThat(backend.name()).isEqualTo("backend");
        assertThat(backend.testCaseCount()).isEqualTo(6);
        assertThat(backend.testCasePercentage()).isEqualByComparingTo("60.00");
        assertThat(backend.tagAssignmentPercentage()).isEqualByComparingTo("40.00");

        TagStatistics frontend = tag(result, 2L);
        assertThat(frontend.testCasePercentage()).isEqualByComparingTo("40.00");
        assertThat(frontend.tagAssignmentPercentage()).isEqualByComparingTo("26.67");

        TagStatistics regression = tag(result, 3L);
        assertThat(regression.testCasePercentage()).isEqualByComparingTo("50.00");
        assertThat(regression.tagAssignmentPercentage()).isEqualByComparingTo("33.33");

        assertThat(result.tagDistribution().stream()
                        .map(TagStatistics::tagAssignmentPercentage)
                        .reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo("100.00");
    }

    @Test
    void tagTestCasePercentagesCanExceedOneHundred() {
        ProjectStatistics result = calculator.calculate(new ProjectStatisticsData(
                2, 0, List.of(), List.of(new TagCount(1L, "a", 2), new TagCount(2L, "b", 2))));

        assertThat(result.totalTagAssignments()).isEqualTo(4);
        assertThat(result.tagDistribution()).allSatisfy(row -> {
            assertThat(row.testCasePercentage()).isEqualByComparingTo("100.00");
            assertThat(row.tagAssignmentPercentage()).isEqualByComparingTo("50.00");
        });
    }

    @Test
    void returnsEmptyTagDistributionWithoutTags() {
        ProjectStatistics result = calculator.calculate(new ProjectStatisticsData(10, 4, List.of(), List.of()));

        assertThat(result.totalTagAssignments()).isZero();
        assertThat(result.tagDistribution()).isEmpty();
    }

    @Test
    void returnsEmptyTagDistributionWhenProjectHasNoTestCases() {
        ProjectStatistics result = calculator.calculate(
                new ProjectStatisticsData(0, 0, List.of(), List.of(new TagCount(1L, "backend", 1))));

        assertThat(result.totalTagAssignments()).isZero();
        assertThat(result.tagDistribution()).isEmpty();
    }

    @Test
    void ordersTagsByNameAndThenById() {
        ProjectStatistics result = calculator.calculate(new ProjectStatisticsData(
                10,
                0,
                List.of(),
                List.of(
                        new TagCount(2L, "zeta", 1),
                        new TagCount(1L, "zeta", 1),
                        new TagCount(3L, "Beta", 1),
                        new TagCount(4L, "alpha", 1))));

        assertThat(result.tagDistribution())
                .extracting(TagStatistics::name)
                .containsExactly("Beta", "alpha", "zeta", "zeta");
        assertThat(result.tagDistribution()).extracting(TagStatistics::tagId).containsExactly(3L, 4L, 1L, 2L);
    }

    @Test
    void ordersUppercaseAndAccentedNamesWithNaturalJavaOrder() {
        ProjectStatistics result = calculator.calculate(new ProjectStatisticsData(
                3,
                0,
                List.of(),
                List.of(
                        new TagCount(2L, "backend", 1),
                        new TagCount(1L, "Regresión", 1),
                        new TagCount(3L, "Zebra", 1))));

        assertThat(result.tagDistribution())
                .extracting(TagStatistics::name)
                .containsExactly("Regresión", "Zebra", "backend");
    }

    @Test
    void excludesTagsWithZeroCount() {
        ProjectStatistics result = calculator.calculate(new ProjectStatisticsData(
                10, 0, List.of(), List.of(new TagCount(1L, "unused", 0), new TagCount(2L, "frontend", 2))));

        assertThat(result.totalTagAssignments()).isEqualTo(2);
        assertThat(result.tagDistribution()).extracting(TagStatistics::tagId).containsExactly(2L);
    }

    private TagStatistics tag(ProjectStatistics result, Long tagId) {
        return result.tagDistribution().stream()
                .filter(row -> row.tagId().equals(tagId))
                .findFirst()
                .orElseThrow();
    }
}
