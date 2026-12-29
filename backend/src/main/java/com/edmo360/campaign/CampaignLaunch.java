package com.edmo360.campaign;

import com.edmo360.auth.User;
import com.edmo360.planning.PlanLine;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A snapshot of what went live. The launch is simulated: nothing is sent to an advertising platform. */
@Entity
@Table(name = "campaign_launches")
public class CampaignLaunch {

    @Id
    private UUID campaignId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campaign_id")
    private Campaign campaign;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "launched_by")
    private User launchedBy;

    private Instant launchedAt;
    private BigDecimal totalBudget;
    private int estimatedRegistrations;

    @ElementCollection
    @CollectionTable(name = "campaign_launch_channels", joinColumns = @JoinColumn(name = "campaign_id"))
    @OrderColumn(name = "position")
    private List<LaunchedChannel> channels = new ArrayList<>();

    protected CampaignLaunch() {
    }

    CampaignLaunch(Campaign campaign, User launchedBy, Instant launchedAt, List<PlanLine> lines) {
        this.campaign = campaign;
        this.launchedBy = launchedBy;
        this.launchedAt = launchedAt;
        this.totalBudget = lines.stream().map(PlanLine::budget).reduce(BigDecimal.ZERO, BigDecimal::add);
        this.estimatedRegistrations = lines.stream().mapToInt(PlanLine::estimatedRegistrations).sum();
        lines.forEach(line -> channels.add(new LaunchedChannel(line)));
    }

    public User getLaunchedBy() {
        return launchedBy;
    }

    public Instant getLaunchedAt() {
        return launchedAt;
    }

    public BigDecimal getTotalBudget() {
        return totalBudget;
    }

    public int getEstimatedRegistrations() {
        return estimatedRegistrations;
    }

    public List<LaunchedChannel> getChannels() {
        return channels;
    }
}
