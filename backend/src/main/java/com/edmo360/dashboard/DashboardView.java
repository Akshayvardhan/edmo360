package com.edmo360.dashboard;

import com.edmo360.audit.AuditEntry;
import com.edmo360.campaign.CampaignStatus;
import com.edmo360.campaign.dto.CampaignListItem;
import com.edmo360.planning.Channel;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** @param pendingApprovals plans and assets waiting for a decision, including assets blocked by a check */
public record DashboardView(
        int totalCampaigns,
        int activeCampaigns,
        int pendingApprovals,
        int estimatedRegistrations,
        BigDecimal allocatedBudget,
        Map<CampaignStatus, Long> statusCounts,
        List<ChannelTotal> channels,
        List<CampaignListItem> campaigns,
        List<AuditEntry> recentActivity,
        List<EventView> upcomingEvents) {

    public record ChannelTotal(Channel channel, BigDecimal budget, int estimatedRegistrations, int campaigns) {
    }
}
