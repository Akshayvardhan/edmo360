package com.edmo360.planning;

import com.edmo360.planning.PlanWarning.Code;
import com.edmo360.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlanAnalyzerTest {

    private static final BigDecimal BUDGET = new BigDecimal("4000");

    private final PlanAnalyzer analyzer = new PlanAnalyzer(TestData.ASSUMPTIONS);

    @ParameterizedTest
    @CsvSource({"1000, 22, 45", "1000, 10, 100", "0, 10, 0", "9.99, 10, 0", "1000.50, 0.50, 2001"})
    void estimatedRegistrationsAreBudgetDividedByCostRoundedDown(BigDecimal budget, BigDecimal cost, int expected) {
        assertThat(Estimates.registrations(budget, cost)).isEqualTo(expected);
    }

    @Test
    void aZeroCostIsRejectedInsteadOfDividingByZero() {
        assertThatThrownBy(() -> Estimates.registrations(BUDGET, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void totalsCountOnlySelectedChannels() {
        PlanSummary summary = analyze(500,
                line(Channel.META_ADS, 10, 1500, true),
                line(Channel.EMAIL, 4, 600, true),
                line(Channel.LINKEDIN_ADS, 38, 1900, false));

        assertThat(summary.selectedBudget()).isEqualByComparingTo("2100");
        assertThat(summary.remainingBudget()).isEqualByComparingTo("1900");
        assertThat(summary.budgetUtilization()).isEqualByComparingTo("52.5");
        assertThat(summary.estimatedRegistrations()).isEqualTo(300);
        assertThat(summary.goalAchievement()).isEqualByComparingTo("60.0");
        assertThat(summary.topChannel()).isEqualTo(Channel.META_ADS);
    }

    @Test
    void spendingMoreThanTheBudgetBlocksApproval() {
        PlanSummary summary = analyze(100, line(Channel.META_ADS, 10, 2500, true), line(Channel.EMAIL, 4, 2500, true));

        assertThat(summary.warnings()).extracting(PlanWarning::code).containsExactly(Code.OVER_BUDGET);
        assertThat(summary.canBeApproved()).isFalse();
    }

    @Test
    void fallingShortOfTheGoalWarnsButDoesNotBlock() {
        PlanSummary summary = analyze(900, line(Channel.META_ADS, 10, 2000, true), line(Channel.GOOGLE_SEARCH, 22, 2000, true));

        assertThat(summary.warnings()).extracting(PlanWarning::code).containsExactly(Code.BELOW_GOAL);
        assertThat(summary.canBeApproved()).isTrue();
    }

    @Test
    void oneDominantChannelRaisesAConcentrationWarning() {
        PlanSummary summary = analyze(100, line(Channel.META_ADS, 10, 3000, true), line(Channel.EMAIL, 4, 1000, true));

        assertThat(summary.warnings()).extracting(PlanWarning::code).containsExactly(Code.CONCENTRATED);
    }

    @Test
    void aPlanWithoutChannelsOrWithAnEmptyChannelCannotBeApproved() {
        assertThat(analyze(100, line(Channel.META_ADS, 10, 3000, false)).canBeApproved()).isFalse();
        assertThat(analyze(100, line(Channel.META_ADS, 10, 0, true)).canBeApproved()).isFalse();
    }

    private PlanSummary analyze(int goal, PlanLine... lines) {
        return analyzer.analyze(BUDGET, goal, List.of(lines), 60);
    }

    static PlanLine line(Channel channel, int cost, int budget, boolean selected) {
        return new PlanLine(channel, BigDecimal.valueOf(cost), BigDecimal.valueOf(budget), selected);
    }
}
