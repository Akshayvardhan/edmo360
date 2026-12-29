package com.edmo360.planning;

import com.edmo360.planning.PlanningAssumptions.ChannelProfile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Turns a brief into 4 to 6 channel recommendations. Rule-based and deterministic:
 * the same brief and assumptions always produce the same plan.
 */
public class RecommendationEngine {

    private final PlanningAssumptions assumptions;

    public RecommendationEngine(PlanningAssumptions assumptions) {
        this.assumptions = assumptions;
    }

    public List<ChannelRecommendation> recommend(Brief brief) {
        AudienceSegment segment = AudienceSegment.classify(brief.program(), brief.audience());
        List<ChannelProfile> channels = viableChannels(brief.budget(), segment);
        BigDecimal totalWeight = totalWeight(channels, segment);

        List<ChannelRecommendation> recommendations = new ArrayList<>();
        BigDecimal allocated = BigDecimal.ZERO;
        for (int i = 0; i < channels.size(); i++) {
            ChannelProfile profile = channels.get(i);
            // Channels are sorted by weight, so the first one also takes the rounding remainder.
            BigDecimal budget = roundDown(share(brief.budget(), profile, segment, totalWeight));
            allocated = allocated.add(budget);
            recommendations.add(new ChannelRecommendation(
                    profile.channel(),
                    fill(profile.audience(), brief),
                    profile.objective(),
                    fill(profile.rationale(), brief),
                    costPerRegistration(profile, brief.eventType(), segment),
                    budget));
        }
        ChannelRecommendation lead = recommendations.get(0);
        BigDecimal remainder = brief.budget().subtract(allocated);
        recommendations.set(0, new ChannelRecommendation(lead.channel(), lead.audience(), lead.objective(),
                lead.rationale(), lead.costPerRegistration(), lead.recommendedBudget().add(remainder)));
        return List.copyOf(recommendations);
    }

    /** Drops channels whose share would be too small to run, keeping at least the minimum number. */
    private List<ChannelProfile> viableChannels(BigDecimal budget, AudienceSegment segment) {
        List<ChannelProfile> channels = new ArrayList<>(assumptions.channels().stream()
                .filter(profile -> weight(profile, segment).signum() > 0)
                .sorted(Comparator.comparing((ChannelProfile profile) -> weight(profile, segment)).reversed())
                .toList());
        while (channels.size() > assumptions.minimumChannels()) {
            BigDecimal totalWeight = totalWeight(channels, segment);
            ChannelProfile tooThin = channels.stream()
                    .filter(p -> share(budget, p, segment, totalWeight).compareTo(p.minimumBudget()) < 0)
                    .max(Comparator.comparing(ChannelProfile::minimumBudget))
                    .orElse(null);
            if (tooThin == null) {
                break;
            }
            channels.remove(tooThin);
        }
        return channels;
    }

    private BigDecimal costPerRegistration(ChannelProfile profile, EventType eventType, AudienceSegment segment) {
        return profile.costPerRegistration()
                .multiply(assumptions.eventCostMultipliers().getOrDefault(eventType, BigDecimal.ONE))
                .multiply(profile.costMultipliers().getOrDefault(segment, BigDecimal.ONE))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal share(BigDecimal budget, ChannelProfile profile, AudienceSegment segment, BigDecimal total) {
        return budget.multiply(weight(profile, segment)).divide(total, 2, RoundingMode.DOWN);
    }

    private BigDecimal totalWeight(List<ChannelProfile> channels, AudienceSegment segment) {
        return channels.stream().map(p -> weight(p, segment)).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal weight(ChannelProfile profile, AudienceSegment segment) {
        return profile.weights().getOrDefault(segment, BigDecimal.ZERO);
    }

    private BigDecimal roundDown(BigDecimal amount) {
        BigDecimal step = BigDecimal.valueOf(assumptions.budgetStep());
        return amount.divide(step, 0, RoundingMode.DOWN).multiply(step);
    }

    private static String fill(String template, Brief brief) {
        String audience = brief.audience();
        String text = template
                .replace("{program}", brief.program())
                .replace("{event}", brief.eventType().noun());
        return text.startsWith("{audience}")
                ? text.replace("{audience}", audience)
                : text.replace("{audience}", lowerFirst(audience));
    }

    private static String lowerFirst(String text) {
        boolean acronym = text.length() > 1 && Character.isUpperCase(text.charAt(1));
        return text.isEmpty() || acronym ? text : text.substring(0, 1).toLowerCase(Locale.ROOT) + text.substring(1);
    }
}
