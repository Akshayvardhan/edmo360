package com.edmo360.planning;

/** @param blocking true when the plan cannot be approved until this is resolved */
public record PlanWarning(Code code, boolean blocking, String message, String suggestion) {

    public enum Code { NO_CHANNELS, EMPTY_BUDGET, OVER_BUDGET, BELOW_GOAL, CONCENTRATED, SHORT_LEAD_TIME }
}
