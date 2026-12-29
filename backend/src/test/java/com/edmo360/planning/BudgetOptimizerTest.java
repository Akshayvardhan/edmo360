package com.edmo360.planning;

import com.edmo360.support.TestData;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BudgetOptimizerTest {

    private static final BigDecimal BUDGET = new BigDecimal("4000");

    private final BudgetOptimizer optimizer = new BudgetOptimizer(TestData.ASSUMPTIONS);

    @Test
    void liftsTheSampleCampaignAboveItsGoalWithoutSpendingMore() {
        List<PlanLine> lines = new RecommendationEngine(TestData.ASSUMPTIONS).recommend(TestData.mbaWebinar()).stream()
                .map(r -> new PlanLine(r.channel(), r.costPerRegistration(), r.recommendedBudget(), true)).toList();

        Optimization result = optimizer.optimize(BUDGET, lines);

        assertThat(result.registrationsBefore()).isEqualTo(440);
        assertThat(result.registrationsAfter()).isEqualTo(508);
        assertThat(result.spendAfter()).isEqualByComparingTo(BUDGET);
    }

    @Test
    void neverExceedsAChannelCeilingAndKeepsEveryChannelActive() {
        Optimization result = optimizer.optimize(BUDGET, List.of(
                PlanAnalyzerTest.line(Channel.EMAIL, 4, 100, true),
                PlanAnalyzerTest.line(Channel.META_ADS, 10, 100, true),
                PlanAnalyzerTest.line(Channel.GOOGLE_SEARCH, 22, 3800, true)));

        assertThat(result.budgetFor(Channel.EMAIL)).isEqualByComparingTo("600");
        assertThat(result.budgetFor(Channel.META_ADS)).isEqualByComparingTo("1800");
        assertThat(result.budgetFor(Channel.GOOGLE_SEARCH)).isEqualByComparingTo("1600");
        assertThat(result.changes()).allSatisfy(change -> assertThat(change.budgetAfter()).isGreaterThanOrEqualTo(new BigDecimal("200")));
    }

    @Test
    void reportsMoneyItCannotPlaceInsteadOfHidingIt() {
        Optimization result = optimizer.optimize(BUDGET, List.of(PlanAnalyzerTest.line(Channel.EMAIL, 4, 4000, true)));

        assertThat(result.spendAfter()).isEqualByComparingTo("600");
        assertThat(result.unallocated()).isEqualByComparingTo("3400");
        assertThat(result.explanation()).anyMatch(line -> line.contains("$3,400 stays unallocated"));
    }

    @Test
    void ignoresChannelsTheUserDidNotSelect() {
        Optimization result = optimizer.optimize(BUDGET, List.of(
                PlanAnalyzerTest.line(Channel.META_ADS, 10, 1000, true),
                PlanAnalyzerTest.line(Channel.EMAIL, 4, 1000, false)));

        assertThat(result.changes()).extracting(Optimization.Change::channel).containsExactly(Channel.META_ADS);
        assertThatThrownBy(() -> optimizer.optimize(BUDGET, List.of())).isInstanceOf(IllegalArgumentException.class);
    }
}
