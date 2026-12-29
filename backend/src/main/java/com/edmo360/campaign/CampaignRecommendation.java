package com.edmo360.campaign;

import com.edmo360.planning.Channel;
import com.edmo360.planning.ChannelRecommendation;
import com.edmo360.planning.PlanLine;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "campaign_recommendations")
public class CampaignRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Campaign campaign;

    @Enumerated(EnumType.STRING)
    private Channel channel;

    private short position;
    private String audience;
    private String objective;
    private String rationale;
    private BigDecimal costPerRegistration;
    private BigDecimal recommendedBudget;
    private BigDecimal budget;
    private boolean selected;

    protected CampaignRecommendation() {
    }

    CampaignRecommendation(Campaign campaign, int position, ChannelRecommendation recommendation) {
        this.campaign = campaign;
        this.position = (short) position;
        this.channel = recommendation.channel();
        this.audience = recommendation.audience();
        this.objective = recommendation.objective();
        this.rationale = recommendation.rationale();
        this.costPerRegistration = recommendation.costPerRegistration();
        this.recommendedBudget = recommendation.recommendedBudget();
        this.budget = recommendation.recommendedBudget();
        this.selected = true;
    }

    void setBudget(BigDecimal budget) {
        this.budget = budget;
    }

    void setSelected(boolean selected) {
        this.selected = selected;
    }

    PlanLine toPlanLine() {
        return new PlanLine(channel, costPerRegistration, budget, selected);
    }

    public UUID getId() {
        return id;
    }

    public Channel getChannel() {
        return channel;
    }

    public String getAudience() {
        return audience;
    }

    public String getObjective() {
        return objective;
    }

    public String getRationale() {
        return rationale;
    }

    public BigDecimal getCostPerRegistration() {
        return costPerRegistration;
    }

    public BigDecimal getRecommendedBudget() {
        return recommendedBudget;
    }

    public BigDecimal getBudget() {
        return budget;
    }

    public boolean isSelected() {
        return selected;
    }
}
