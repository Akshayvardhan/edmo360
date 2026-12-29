package com.edmo360.campaign;

import com.edmo360.planning.Brief;
import com.edmo360.planning.EventType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "campaign_briefs")
public class CampaignBrief {

    @Id
    private UUID campaignId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campaign_id")
    private Campaign campaign;

    @Enumerated(EnumType.STRING)
    private EventType eventType;

    private String program;
    private LocalDate eventDate;
    private LocalTime eventTime;
    private String audience;
    private int registrationGoal;
    private BigDecimal paidBudget;

    protected CampaignBrief() {
    }

    CampaignBrief(Campaign campaign, Brief brief) {
        this.campaign = campaign;
        update(brief);
    }

    final void update(Brief brief) {
        eventType = brief.eventType();
        program = brief.program();
        eventDate = brief.eventDate();
        eventTime = brief.eventTime();
        audience = brief.audience();
        registrationGoal = brief.registrationGoal();
        paidBudget = brief.budget();
    }

    public Brief toBrief() {
        return new Brief(campaign.getTitle(), eventType, program, eventDate, eventTime, audience,
                registrationGoal, paidBudget);
    }

    public LocalDate getEventDate() {
        return eventDate;
    }

    public int getRegistrationGoal() {
        return registrationGoal;
    }

    public BigDecimal getPaidBudget() {
        return paidBudget;
    }
}
