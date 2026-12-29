package com.edmo360.campaign;

import com.edmo360.auth.User;
import com.edmo360.common.DomainException;
import com.edmo360.planning.Brief;
import com.edmo360.planning.ChannelRecommendation;
import com.edmo360.planning.PlanLine;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The aggregate root. Every change goes through the campaign and moves {@code updatedAt}, which also moves
 * {@code version}, so two people changing the same campaign at once cannot overwrite each other silently.
 */
@Entity
@Table(name = "campaigns")
public class Campaign {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String title;

    @Enumerated(EnumType.STRING)
    private CampaignStatus status = CampaignStatus.PLANNING;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by")
    private User createdBy;

    private Instant createdAt;
    private Instant updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_approved_by")
    private User planApprovedBy;

    private Instant planApprovedAt;

    @Version
    private long version;

    @OneToOne(mappedBy = "campaign", cascade = CascadeType.ALL)
    private CampaignBrief brief;

    @OneToMany(mappedBy = "campaign", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<CampaignRecommendation> recommendations = new ArrayList<>();

    @OneToMany(mappedBy = "campaign", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CampaignAsset> assets = new ArrayList<>();

    @OneToOne(mappedBy = "campaign", cascade = CascadeType.ALL)
    private CampaignLaunch launch;

    protected Campaign() {
    }

    Campaign(Brief brief, User createdBy, Instant now) {
        this.title = brief.title();
        this.createdBy = createdBy;
        this.createdAt = now;
        this.updatedAt = now;
        this.brief = new CampaignBrief(this, brief);
    }

    void requireStatus(CampaignStatus required, String explanation) {
        if (status != required) {
            throw DomainException.conflict("WRONG_STAGE", explanation);
        }
    }

    void touch(Instant now) {
        updatedAt = now;
    }

    void updateBrief(Brief newBrief, Instant now) {
        title = newBrief.title();
        brief.update(newBrief);
        touch(now);
    }

    void addRecommendations(List<ChannelRecommendation> items) {
        for (int i = 0; i < items.size(); i++) {
            recommendations.add(new CampaignRecommendation(this, i, items.get(i)));
        }
    }

    void approvePlan(User user, Instant now) {
        status = CampaignStatus.IN_REVIEW;
        planApprovedBy = user;
        planApprovedAt = now;
        touch(now);
    }

    void reopenPlan(Instant now) {
        status = CampaignStatus.PLANNING;
        planApprovedBy = null;
        planApprovedAt = null;
        touch(now);
    }

    void launch(User user, Instant now) {
        launch = new CampaignLaunch(this, user, now, selectedLines());
        status = CampaignStatus.LAUNCHED;
        touch(now);
    }

    List<PlanLine> planLines() {
        return recommendations.stream().map(CampaignRecommendation::toPlanLine).toList();
    }

    List<PlanLine> selectedLines() {
        return planLines().stream().filter(PlanLine::selected).toList();
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public CampaignStatus getStatus() {
        return status;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public User getPlanApprovedBy() {
        return planApprovedBy;
    }

    public Instant getPlanApprovedAt() {
        return planApprovedAt;
    }

    public CampaignBrief getBrief() {
        return brief;
    }

    public List<CampaignRecommendation> getRecommendations() {
        return recommendations;
    }

    public List<CampaignAsset> getAssets() {
        return assets;
    }

    public CampaignLaunch getLaunch() {
        return launch;
    }
}
