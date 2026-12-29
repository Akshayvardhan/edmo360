package com.edmo360.campaign.dto;

import jakarta.validation.constraints.AssertTrue;

public record LaunchRequest(@AssertTrue(message = "Confirm the launch") boolean confirmed) {
}
