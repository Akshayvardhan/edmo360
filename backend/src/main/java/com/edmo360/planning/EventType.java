package com.edmo360.planning;

public enum EventType {
    WEBINAR("webinar"),
    INFO_SESSION("info session"),
    WORKSHOP("workshop"),
    OPEN_HOUSE("open house"),
    CAMPUS_TOUR("campus tour");

    private final String noun;

    EventType(String noun) {
        this.noun = noun;
    }

    /** How the event is named inside a sentence. */
    public String noun() {
        return noun;
    }

    public boolean isOnCampus() {
        return this == OPEN_HOUSE || this == CAMPUS_TOUR;
    }
}
