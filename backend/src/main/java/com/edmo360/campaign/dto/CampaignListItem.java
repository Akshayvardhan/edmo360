package com.edmo360.campaign.dto;

import com.edmo360.campaign.CampaignStatus;
import com.edmo360.planning.EventType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record CampaignListItem(
        UUID id,
        String title,
        EventType eventType,
        String program,
        LocalDate eventDate,
        CampaignStatus status,
        CampaignView.HealthStatus health,
        BigDecimal availableBudget,
        BigDecimal allocatedBudget,
        int estimatedRegistrations,
        int registrationGoal,
        CampaignView.ApprovalProgress approvals,
        Instant updatedAt) {

    public static CampaignListItem of(CampaignView c) {
        return new CampaignListItem(c.id(), c.title(), c.brief().eventType(), c.brief().program(),
                c.brief().eventDate(), c.status(), c.health().status(), c.plan().summary().availableBudget(),
                c.plan().summary().selectedBudget(), c.plan().summary().estimatedRegistrations(),
                c.brief().registrationGoal(), c.approvals(), c.updatedAt());
    }
}
