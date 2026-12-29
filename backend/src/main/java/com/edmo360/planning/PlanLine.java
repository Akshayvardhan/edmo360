package com.edmo360.planning;

import java.math.BigDecimal;

/** One channel in a plan, reduced to the numbers the calculations need. */
public record PlanLine(Channel channel, BigDecimal costPerRegistration, BigDecimal budget, boolean selected) {

    public int estimatedRegistrations() {
        return Estimates.registrations(budget, costPerRegistration);
    }

    public PlanLine withBudget(BigDecimal newBudget) {
        return new PlanLine(channel, costPerRegistration, newBudget, selected);
    }
}
