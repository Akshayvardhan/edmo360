package com.edmo360.planning;

import com.edmo360.planning.PlanWarning.Code;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Totals a plan and explains what is wrong with it. */
public class PlanAnalyzer {

    private static final int SHORT_LEAD_DAYS = 21;

    private final PlanningAssumptions assumptions;

    public PlanAnalyzer(PlanningAssumptions assumptions) {
        this.assumptions = assumptions;
    }

    public PlanSummary analyze(BigDecimal availableBudget, int goal, List<PlanLine> lines, long daysToEvent) {
        List<PlanLine> selected = lines.stream().filter(PlanLine::selected).toList();
        BigDecimal spend = selected.stream().map(PlanLine::budget).reduce(BigDecimal.ZERO, BigDecimal::add);
        int registrations = selected.stream().mapToInt(PlanLine::estimatedRegistrations).sum();
        Channel top = selected.stream()
                .max(Comparator.comparingInt(PlanLine::estimatedRegistrations))
                .map(PlanLine::channel)
                .orElse(null);

        return new PlanSummary(
                availableBudget,
                spend,
                availableBudget.subtract(spend),
                Estimates.percentOf(spend, availableBudget),
                registrations,
                goal,
                Estimates.percentOf(BigDecimal.valueOf(registrations), BigDecimal.valueOf(goal)),
                top,
                warnings(availableBudget, goal, selected, spend, registrations, daysToEvent));
    }

    private List<PlanWarning> warnings(BigDecimal available, int goal, List<PlanLine> selected,
                                       BigDecimal spend, int registrations, long daysToEvent) {
        List<PlanWarning> warnings = new ArrayList<>();
        if (selected.isEmpty()) {
            warnings.add(new PlanWarning(Code.NO_CHANNELS, true,
                    "No channels are selected.", "Select at least one channel to build a plan."));
            return warnings;
        }
        selected.stream().filter(line -> line.budget().signum() == 0).forEach(line ->
                warnings.add(new PlanWarning(Code.EMPTY_BUDGET, true,
                        line.channel().label() + " is selected but has no budget.",
                        "Give it a budget or remove it from the plan.")));

        if (spend.compareTo(available) > 0) {
            warnings.add(new PlanWarning(Code.OVER_BUDGET, true,
                    "The selected budget is " + money(spend.subtract(available)) + " over the available "
                            + money(available) + ".",
                    "Lower a channel budget, remove a channel or run Optimize allocation."));
        }
        if (registrations < goal) {
            warnings.add(new PlanWarning(Code.BELOW_GOAL, false,
                    "The plan is " + (goal - registrations) + " registrations short of the goal of " + goal + ".",
                    shortfallSuggestion(available, goal, spend, registrations)));
        }
        selected.stream().max(Comparator.comparing(PlanLine::budget)).ifPresent(largest -> {
            BigDecimal limit = spend.multiply(assumptions.concentrationThreshold());
            if (spend.signum() > 0 && largest.budget().compareTo(limit) > 0) {
                warnings.add(new PlanWarning(Code.CONCENTRATED, false,
                        largest.channel().label() + " takes "
                                + Estimates.percentOf(largest.budget(), spend).setScale(0, RoundingMode.HALF_UP)
                                + "% of the selected budget.",
                        "Spread spend over more channels so the result does not depend on one."));
            }
        });
        if (daysToEvent >= 0 && daysToEvent < SHORT_LEAD_DAYS) {
            warnings.add(new PlanWarning(Code.SHORT_LEAD_TIME, false,
                    "The event is " + (daysToEvent == 0 ? "today" : "in " + daysToEvent + " days") + ".",
                    "Launch soon: ad reviews and email reminders need time before the event."));
        }
        return List.copyOf(warnings);
    }

    private static String shortfallSuggestion(BigDecimal available, int goal, BigDecimal spend, int registrations) {
        if (spend.compareTo(available) < 0) {
            return money(available.subtract(spend)) + " is still unallocated. Add it to a channel or run Optimize allocation.";
        }
        if (registrations == 0) {
            return "Increase channel budgets to generate registrations.";
        }
        BigDecimal needed = spend.multiply(BigDecimal.valueOf(goal))
                .divide(BigDecimal.valueOf(registrations), 0, RoundingMode.UP);
        return "At this channel mix the goal needs about " + money(needed)
                + ". Run Optimize allocation, raise the budget or lower the goal.";
    }

    static String money(BigDecimal amount) {
        boolean whole = amount.stripTrailingZeros().scale() <= 0;
        return String.format(java.util.Locale.US, whole ? "$%,.0f" : "$%,.2f", amount);
    }
}
