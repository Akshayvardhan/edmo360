package com.edmo360.planning;

import java.math.BigDecimal;
import java.util.List;

/** A proposed reallocation. Nothing changes until the user applies it. */
public record Optimization(
        List<Change> changes,
        int registrationsBefore,
        int registrationsAfter,
        BigDecimal spendBefore,
        BigDecimal spendAfter,
        BigDecimal unallocated,
        List<String> explanation) {

    public record Change(
            Channel channel,
            BigDecimal costPerRegistration,
            BigDecimal budgetBefore,
            BigDecimal budgetAfter,
            int registrationsBefore,
            int registrationsAfter,
            String reason) {
    }

    public BigDecimal budgetFor(Channel channel) {
        return changes.stream().filter(change -> change.channel() == channel).findFirst()
                .orElseThrow().budgetAfter();
    }
}
