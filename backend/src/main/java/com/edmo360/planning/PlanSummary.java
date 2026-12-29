package com.edmo360.planning;

import java.math.BigDecimal;
import java.util.List;

public record PlanSummary(
        BigDecimal availableBudget,
        BigDecimal selectedBudget,
        BigDecimal remainingBudget,
        BigDecimal budgetUtilization,
        int estimatedRegistrations,
        int registrationGoal,
        BigDecimal goalAchievement,
        Channel topChannel,
        List<PlanWarning> warnings) {

    public boolean canBeApproved() {
        return warnings.stream().noneMatch(PlanWarning::blocking);
    }
}
