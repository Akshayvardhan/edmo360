package com.edmo360.planning;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** The one place where the estimate formula lives. */
public final class Estimates {

    private Estimates() {
    }

    /** Estimated registrations = budget / cost per registration, rounded down: nobody half-registers. */
    public static int registrations(BigDecimal budget, BigDecimal costPerRegistration) {
        if (costPerRegistration.signum() <= 0) {
            throw new IllegalArgumentException("Cost per registration must be greater than zero");
        }
        return budget.divide(costPerRegistration, 0, RoundingMode.DOWN).intValueExact();
    }

    public static BigDecimal percentOf(BigDecimal part, BigDecimal whole) {
        if (whole.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return part.multiply(BigDecimal.valueOf(100)).divide(whole, 1, RoundingMode.HALF_UP);
    }
}
