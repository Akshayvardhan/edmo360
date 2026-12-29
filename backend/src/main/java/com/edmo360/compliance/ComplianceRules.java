package com.edmo360.compliance;

import java.util.List;
import java.util.Map;

/**
 * The rule book, loaded from compliance-rules.json. The API also serves this file to the browser,
 * so live editor feedback and server enforcement use the same limits and patterns.
 */
public record ComplianceRules(
        Map<String, Limits> limits,
        String negatedClaim,
        List<ClaimRule> claims,
        List<ClaimRule> cautions,
        FormRules form) {

    public record Limits(int headline, int primaryText, int description, int callToAction) {
    }

    public record ClaimRule(String code, String label, String message, String recommendation, List<String> patterns) {
    }

    public record FormRules(String consentKey, String emailKey, List<String> supportedTypes) {
    }
}
