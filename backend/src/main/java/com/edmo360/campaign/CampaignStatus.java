package com.edmo360.campaign;

public enum CampaignStatus {
    /** The brief is saved and channels and budgets can change. */
    PLANNING,
    /** The plan is approved and locked. Assets are being reviewed. */
    IN_REVIEW,
    /** Launched. Nothing can change any more. */
    LAUNCHED
}
