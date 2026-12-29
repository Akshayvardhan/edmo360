package com.edmo360.planning;

public enum Channel {
    GOOGLE_SEARCH("Google Search"),
    META_ADS("Meta Ads"),
    LINKEDIN_ADS("LinkedIn Ads"),
    RETARGETING("Retargeting"),
    EMAIL("Email Marketing"),
    ORGANIC_SOCIAL("Organic Social Media");

    private final String label;

    Channel(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
