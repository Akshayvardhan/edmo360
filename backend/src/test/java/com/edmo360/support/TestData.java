package com.edmo360.support;

import com.edmo360.compliance.AssetContent;
import com.edmo360.compliance.ComplianceRules;
import com.edmo360.planning.Brief;
import com.edmo360.planning.EventType;
import com.edmo360.planning.PlanningAssumptions;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Loads the real production rule files, so the tests fail if someone breaks them. */
public final class TestData {

    public static final ObjectMapper JSON = new ObjectMapper();
    public static final PlanningAssumptions ASSUMPTIONS = read("/planning-assumptions.json", PlanningAssumptions.class);
    public static final ComplianceRules RULES = read("/compliance-rules.json", ComplianceRules.class);

    private TestData() {
    }

    public static Brief mbaWebinar() {
        return new Brief("Online MBA Admissions Webinar", EventType.WEBINAR, "Online MBA", LocalDate.of(2027, 1, 14),
                LocalTime.of(18, 0), "Working professionals aged 22-35", 500, new BigDecimal("4000"));
    }

    public static AssetContent googleAd(String headline, String description) {
        return new AssetContent("GOOGLE_SEARCH", headline, "Curriculum, costs and deadlines explained.", description,
                "Register free", List.of(), null);
    }

    public static <T> T read(String resource, Class<T> type) {
        try (InputStream in = TestData.class.getResourceAsStream(resource)) {
            return JSON.readValue(in, type);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
