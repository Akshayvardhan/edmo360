package com.edmo360.planning;

import java.math.BigDecimal;

public record ChannelRecommendation(
        Channel channel,
        String audience,
        String objective,
        String rationale,
        BigDecimal costPerRegistration,
        BigDecimal recommendedBudget) {
}
