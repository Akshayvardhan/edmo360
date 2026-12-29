package com.edmo360.campaign.dto;

import com.edmo360.planning.Brief;
import com.edmo360.planning.EventType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public record BriefRequest(
        @NotNull(message = "Choose an event type")
        EventType eventType,

        @NotNull(message = "Enter a program") @Size(min = 2, max = 80, message = "Use 2 to 80 characters")
        String program,

        @NotNull(message = "Enter a campaign title") @Size(min = 5, max = 120, message = "Use 5 to 120 characters")
        String title,

        @NotNull(message = "Choose a date")
        LocalDate eventDate,

        @NotNull(message = "Choose a time")
        LocalTime eventTime,

        @NotNull(message = "Describe the audience") @Size(min = 5, max = 160, message = "Use 5 to 160 characters")
        String audience,

        @NotNull(message = "Enter a registration goal")
        @Min(value = 1, message = "The goal must be at least 1")
        @Max(value = 100_000, message = "The goal can be at most 100,000")
        Integer registrationGoal,

        @NotNull(message = "Enter a budget")
        @DecimalMin(value = "100", message = "The budget must be at least $100")
        @DecimalMax(value = "1000000", message = "The budget can be at most $1,000,000")
        @Digits(integer = 7, fraction = 2, message = "Use at most two decimal places")
        BigDecimal paidBudget) {

    /** Trims before validation, so spaces alone do not count as text. */
    public BriefRequest {
        program = strip(program);
        title = strip(title);
        audience = strip(audience);
    }

    private static String strip(String text) {
        return text == null ? null : text.strip();
    }

    public Brief toBrief() {
        return new Brief(title, eventType, program, eventDate, eventTime, audience, registrationGoal, paidBudget);
    }
}
