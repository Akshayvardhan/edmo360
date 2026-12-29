package com.edmo360.campaign.dto;

import jakarta.validation.constraints.NotNull;

/** @param revision the revision the reviewer read, so nobody approves words they have not seen */
public record AssetApprovalRequest(@NotNull Integer revision) {
}
