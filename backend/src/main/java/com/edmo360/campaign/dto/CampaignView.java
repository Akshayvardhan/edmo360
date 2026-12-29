package com.edmo360.campaign.dto;

import com.edmo360.campaign.CampaignStatus;
import com.edmo360.campaign.FieldType;
import com.edmo360.compliance.CheckResult;
import com.edmo360.generation.CopyFormat;
import com.edmo360.generation.GeneratedCopy;
import com.edmo360.planning.Channel;
import com.edmo360.planning.EventType;
import com.edmo360.planning.PlanSummary;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** Everything a campaign screen needs. Every campaign action returns it, so the client never guesses new state. */
public record CampaignView(
        UUID id,
        String title,
        CampaignStatus status,
        String createdBy,
        Instant createdAt,
        Instant updatedAt,
        Brief brief,
        long daysToEvent,
        Plan plan,
        List<Asset> assets,
        ApprovalProgress approvals,
        Readiness readiness,
        Health health,
        Launch launch) {

    public record Brief(EventType eventType, String program, LocalDate eventDate, LocalTime eventTime,
                        String audience, int registrationGoal, BigDecimal paidBudget) {
    }

    public record Plan(PlanSummary summary, List<Recommendation> channels, String approvedBy, Instant approvedAt) {
    }

    /** @param basis the assumption behind the cost per registration */
    public record Recommendation(Channel channel, String audience, String objective, String rationale, String basis,
                                 BigDecimal costPerRegistration, BigDecimal recommendedBudget, BigDecimal budget,
                                 boolean selected, int estimatedRegistrations, BigDecimal goalContribution) {
    }

    public enum ReviewState { APPROVED, PENDING, BLOCKED }

    public record Asset(UUID id, CopyFormat.Type type, Channel channel, String name, String headline,
                        String primaryText, String description, String callToAction, String audience, String objective,
                        List<String> benefits, List<Field> formFields, ReviewState state,
                        GeneratedCopy.Generator generator, int revision, String approvedBy, Instant approvedAt,
                        Instant updatedAt, List<CheckResult> checks) {
    }

    public record Field(String key, String label, FieldType type, boolean required) {
    }

    public record ApprovalProgress(int approved, int pending, int blocked, int total) {
    }

    public record Readiness(boolean ready, List<Requirement> requirements) {
    }

    public record Requirement(String code, String label, boolean met, String detail) {
    }

    public enum HealthStatus { HEALTHY, NEEDS_ATTENTION, BLOCKED }

    public record Health(HealthStatus status, List<String> reasons) {
    }

    public record Launch(Instant launchedAt, String launchedBy, BigDecimal totalBudget, int estimatedRegistrations,
                         List<LaunchedChannel> channels) {
    }

    public record LaunchedChannel(Channel channel, BigDecimal budget, int estimatedRegistrations) {
    }
}
