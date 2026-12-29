package com.edmo360.campaign.dto;

import com.edmo360.planning.Channel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/** Channels that are left out keep their current budget and selection. */
public record PlanUpdateRequest(
        @NotEmpty(message = "Send at least one channel") @Size(max = 10) List<@Valid @NotNull Item> channels) {

    public record Item(
            @NotNull Channel channel,
            @NotNull(message = "Enter a budget")
            @DecimalMin(value = "0", message = "A budget cannot be negative")
            @DecimalMax(value = "1000000", message = "A budget can be at most $1,000,000")
            @Digits(integer = 7, fraction = 2, message = "Use at most two decimal places")
            BigDecimal budget,
            @NotNull Boolean selected) {
    }
}
