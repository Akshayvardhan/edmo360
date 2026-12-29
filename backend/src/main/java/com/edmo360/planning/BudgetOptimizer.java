package com.edmo360.planning;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Reallocates the budget across the channels the user selected.
 *
 * <ol>
 *   <li>Every channel keeps a small minimum, so none goes dark.</li>
 *   <li>The rest goes to the lowest cost per registration first, up to that channel's maximum share.</li>
 * </ol>
 *
 * Because estimates are linear in budget, filling the cheapest channel first is optimal within those limits.
 * The maximum share stands in for diminishing returns: an email list or a retargeting pool runs out.
 */
public class BudgetOptimizer {

    private final PlanningAssumptions assumptions;

    public BudgetOptimizer(PlanningAssumptions assumptions) {
        this.assumptions = assumptions;
    }

    public Optimization optimize(BigDecimal availableBudget, List<PlanLine> lines) {
        List<PlanLine> cheapestFirst = lines.stream()
                .filter(PlanLine::selected)
                .sorted(Comparator.comparing(PlanLine::costPerRegistration))
                .toList();
        if (cheapestFirst.isEmpty()) {
            throw new IllegalArgumentException("Select at least one channel before optimizing.");
        }

        BigDecimal floor = roundDown(availableBudget.multiply(assumptions.minimumShare()));
        Map<Channel, BigDecimal> budgets = new EnumMap<>(Channel.class);
        cheapestFirst.forEach(line -> budgets.put(line.channel(), floor));
        BigDecimal left = availableBudget.subtract(floor.multiply(BigDecimal.valueOf(cheapestFirst.size())));

        for (PlanLine line : cheapestFirst) {
            BigDecimal headroom = cap(availableBudget, line.channel()).subtract(floor);
            BigDecimal extra = left.min(headroom).max(BigDecimal.ZERO);
            budgets.merge(line.channel(), extra, BigDecimal::add);
            left = left.subtract(extra);
        }
        return describe(availableBudget, cheapestFirst, budgets, floor, left);
    }

    private Optimization describe(BigDecimal available, List<PlanLine> lines, Map<Channel, BigDecimal> budgets,
                                  BigDecimal floor, BigDecimal left) {
        List<Optimization.Change> changes = new ArrayList<>();
        for (PlanLine line : lines) {
            BigDecimal after = budgets.get(line.channel());
            BigDecimal cap = cap(available, line.channel());
            String cost = PlanAnalyzer.money(line.costPerRegistration()) + " per registration";
            String reason;
            if (after.compareTo(cap) == 0) {
                reason = "Filled to its " + percent(assumptions.profile(line.channel()).maximumShare())
                        + " ceiling at " + cost + ".";
            } else if (after.compareTo(floor) == 0) {
                reason = "Kept at the " + percent(assumptions.minimumShare()) + " minimum: " + cost
                        + " is higher than the channels funded first.";
            } else {
                reason = "Takes what was left after cheaper channels reached their ceilings, at " + cost + ".";
            }
            changes.add(new Optimization.Change(line.channel(), line.costPerRegistration(), line.budget(), after,
                    line.estimatedRegistrations(), line.withBudget(after).estimatedRegistrations(), reason));
        }

        BigDecimal spendAfter = available.subtract(left);
        List<String> explanation = new ArrayList<>(List.of(
                "Each selected channel first receives " + percent(assumptions.minimumShare())
                        + " of the available budget (" + PlanAnalyzer.money(floor) + ") so it stays active.",
                "The rest goes to the lowest cost per registration first, up to each channel's ceiling."));
        if (left.signum() > 0) {
            explanation.add(PlanAnalyzer.money(left) + " stays unallocated because every selected channel reached "
                    + "its ceiling. Select another channel to use it.");
        }
        return new Optimization(List.copyOf(changes),
                changes.stream().mapToInt(Optimization.Change::registrationsBefore).sum(),
                changes.stream().mapToInt(Optimization.Change::registrationsAfter).sum(),
                lines.stream().map(PlanLine::budget).reduce(BigDecimal.ZERO, BigDecimal::add),
                spendAfter, left, List.copyOf(explanation));
    }

    private BigDecimal cap(BigDecimal available, Channel channel) {
        return roundDown(available.multiply(assumptions.profile(channel).maximumShare()));
    }

    private BigDecimal roundDown(BigDecimal amount) {
        BigDecimal step = BigDecimal.valueOf(assumptions.budgetStep());
        return amount.divide(step, 0, RoundingMode.DOWN).multiply(step);
    }

    private static String percent(BigDecimal share) {
        return share.movePointRight(2).stripTrailingZeros().toPlainString() + "%";
    }
}
