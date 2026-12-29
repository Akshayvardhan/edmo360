package com.edmo360.dashboard;

import com.edmo360.audit.AuditService;
import com.edmo360.campaign.CampaignService;
import com.edmo360.campaign.CampaignStatus;
import com.edmo360.campaign.dto.CampaignListItem;
import com.edmo360.campaign.dto.CampaignView;
import com.edmo360.common.TimeSource;
import com.edmo360.dashboard.DashboardView.ChannelTotal;
import com.edmo360.planning.Channel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private static final int RECENT_ACTIVITY = 8;

    private final CampaignService campaigns;
    private final AuditService audit;
    private final UniversityEventRepository events;
    private final TimeSource time;

    public DashboardService(CampaignService campaigns, AuditService audit, UniversityEventRepository events, TimeSource time) {
        this.campaigns = campaigns;
        this.audit = audit;
        this.events = events;
        this.time = time;
    }

    @Transactional(readOnly = true)
    public DashboardView overview() {
        List<CampaignView> all = campaigns.findAll();
        Map<CampaignStatus, Long> statusCounts = new EnumMap<>(CampaignStatus.class);
        for (CampaignStatus status : CampaignStatus.values()) {
            statusCounts.put(status, all.stream().filter(c -> c.status() == status).count());
        }
        return new DashboardView(
                all.size(),
                (int) all.stream().filter(c -> c.status() == CampaignStatus.LAUNCHED && c.daysToEvent() >= 0).count(),
                all.stream().mapToInt(DashboardService::pendingApprovals).sum(),
                all.stream().mapToInt(c -> c.plan().summary().estimatedRegistrations()).sum(),
                all.stream().map(c -> c.plan().summary().selectedBudget()).reduce(BigDecimal.ZERO, BigDecimal::add),
                statusCounts,
                Arrays.stream(Channel.values()).map(channel -> total(channel, all)).toList(),
                all.stream().map(CampaignListItem::of).toList(),
                audit.latest(RECENT_ACTIVITY),
                upcomingEvents());
    }

    @Transactional(readOnly = true)
    public List<EventView> upcomingEvents() {
        return events.findTop10ByEventDateGreaterThanEqualOrderByEventDateAscEventTimeAsc(time.today())
                .stream().map(EventView::of).toList();
    }

    private static int pendingApprovals(CampaignView campaign) {
        return switch (campaign.status()) {
            case PLANNING -> 1;
            case IN_REVIEW -> campaign.approvals().pending() + campaign.approvals().blocked();
            case LAUNCHED -> 0;
        };
    }

    private static ChannelTotal total(Channel channel, List<CampaignView> campaigns) {
        List<CampaignView.Recommendation> used = campaigns.stream()
                .flatMap(c -> c.plan().channels().stream())
                .filter(r -> r.channel() == channel && r.selected()).toList();
        return new ChannelTotal(channel,
                used.stream().map(CampaignView.Recommendation::budget).reduce(BigDecimal.ZERO, BigDecimal::add),
                used.stream().mapToInt(CampaignView.Recommendation::estimatedRegistrations).sum(), used.size());
    }
}
