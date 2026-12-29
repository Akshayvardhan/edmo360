package com.edmo360.planning;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Every number the planner relies on, loaded from planning-assumptions.json.
 * These are illustrative planning values, not advertising platform predictions.
 */
public record PlanningAssumptions(
        BigDecimal minimumShare,
        BigDecimal concentrationThreshold,
        int budgetStep,
        int minimumChannels,
        Map<EventType, BigDecimal> eventCostMultipliers,
        List<ChannelProfile> channels) {

    /**
     * @param maximumShare  most of the budget the channel can absorb before returns fall away
     * @param minimumBudget below this the channel is too thin to run, so it is not recommended
     * @param weights       default share of budget for each audience segment; 0 leaves the channel out
     */
    public record ChannelProfile(
            Channel channel,
            BigDecimal costPerRegistration,
            BigDecimal maximumShare,
            BigDecimal minimumBudget,
            Map<AudienceSegment, BigDecimal> weights,
            Map<AudienceSegment, BigDecimal> costMultipliers,
            String objective,
            String audience,
            String rationale,
            String basis) {
    }

    public ChannelProfile profile(Channel channel) {
        return channels.stream()
                .filter(profile -> profile.channel() == channel)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No planning assumptions for " + channel));
    }
}
