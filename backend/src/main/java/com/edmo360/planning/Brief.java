package com.edmo360.planning;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/** The event brief as plain data. The planning engine and the text generators work from this alone. */
public record Brief(
        String title,
        EventType eventType,
        String program,
        LocalDate eventDate,
        LocalTime eventTime,
        String audience,
        int registrationGoal,
        BigDecimal budget) {
}
