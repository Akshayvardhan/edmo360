package com.edmo360.campaign;

import com.edmo360.planning.Channel;
import com.edmo360.planning.PlanLine;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.math.BigDecimal;

@Embeddable
public class LaunchedChannel {

    @Enumerated(EnumType.STRING)
    private Channel channel;

    private BigDecimal budget;
    private int estimatedRegistrations;

    protected LaunchedChannel() {
    }

    LaunchedChannel(PlanLine line) {
        this.channel = line.channel();
        this.budget = line.budget();
        this.estimatedRegistrations = line.estimatedRegistrations();
    }

    public Channel getChannel() {
        return channel;
    }

    public BigDecimal getBudget() {
        return budget;
    }

    public int getEstimatedRegistrations() {
        return estimatedRegistrations;
    }
}
