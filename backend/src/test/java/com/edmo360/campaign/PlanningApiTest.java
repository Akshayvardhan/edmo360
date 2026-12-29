package com.edmo360.campaign;

import com.edmo360.support.ApiTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PlanningApiTest extends ApiTest {

    @Test
    void invalidBriefsAreRejectedFieldByField() throws Exception {
        Map<String, Object> brief = brief();
        brief.put("title", "   ");
        brief.put("registrationGoal", 0);
        brief.put("paidBudget", -5);

        send(MANAGER, post("/api/campaigns"), brief).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.title").exists())
                .andExpect(jsonPath("$.fields.registrationGoal").exists())
                .andExpect(jsonPath("$.fields.paidBudget").exists());
    }

    @Test
    void eventsInThePastAreRejected() throws Exception {
        Map<String, Object> brief = brief();
        brief.put("eventDate", "2020-01-14");

        send(MANAGER, post("/api/campaigns"), brief).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("EVENT_IN_PAST"));
    }

    @Test
    void budgetEditsUpdateEstimatesAndSurviveAReload() throws Exception {
        JsonNode campaign = createCampaign();

        ok(put(path(campaign) + "/plan"), plan("META_ADS", 1500, true));

        JsonNode plan = reload(campaign).path("plan");
        JsonNode meta = channel(plan, "META_ADS");
        assertThat(meta.path("budget").decimalValue()).isEqualByComparingTo("1500");
        assertThat(meta.path("estimatedRegistrations").asInt()).isEqualTo(150);
        assertThat(meta.path("goalContribution").decimalValue()).isEqualByComparingTo("30");
    }

    @Test
    void anOverBudgetPlanCanBeSavedButNotApproved() throws Exception {
        JsonNode campaign = createCampaign();
        ok(put(path(campaign) + "/plan"), plan("META_ADS", 9000, true));

        send(MANAGER, post(path(campaign) + "/plan/approval"), null).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PLAN_NOT_APPROVABLE"));
        assertThat(reload(campaign).path("status").asText()).isEqualTo("PLANNING");
    }

    @Test
    void optimizationPreviewChangesNothingUntilItIsApplied() throws Exception {
        JsonNode campaign = createCampaign();

        JsonNode preview = ok(get(path(campaign) + "/plan/optimization"), null);
        assertThat(preview.path("registrationsAfter").asInt()).isGreaterThan(preview.path("registrationsBefore").asInt());
        assertThat(registrations(reload(campaign))).isEqualTo(preview.path("registrationsBefore").asInt());

        ok(post(path(campaign) + "/plan/optimization"), null);
        assertThat(registrations(reload(campaign))).isEqualTo(preview.path("registrationsAfter").asInt());
    }

    @Test
    void approvingThePlanDraftsOneAssetPerChannelPlusLandingPageAndForm() throws Exception {
        JsonNode campaign = createCampaign();
        ok(put(path(campaign) + "/plan"), plan("LINKEDIN_ADS", 0, false));

        JsonNode approved = ok(post(path(campaign) + "/plan/approval"), null);

        assertThat(approved.path("status").asText()).isEqualTo("IN_REVIEW");
        assertThat(approved.path("assets")).hasSize(7);
        assertThat(approved.path("approvals").path("pending").asInt()).isEqualTo(7);
    }

    @Test
    void anApprovedPlanIsLockedUntilItIsReopened() throws Exception {
        JsonNode campaign = campaignInReview();
        send(MANAGER, put(path(campaign) + "/plan"), plan("META_ADS", 100, true)).andExpect(status().isConflict());
        send(MANAGER, put(path(campaign) + "/brief"), brief()).andExpect(status().isConflict());

        ok(post(path(campaign) + "/plan/reopening"), null);
        ok(put(path(campaign) + "/plan"), plan("LINKEDIN_ADS", 0, false));
        JsonNode again = ok(post(path(campaign) + "/plan/approval"), null);

        assertThat(again.path("assets")).hasSize(7);
        assertThat(again.path("assets")).noneMatch(asset -> asset.path("channel").asText().equals("LINKEDIN_ADS"));
    }

    @Test
    void changingTheBriefReplacesRecommendationsAndOldDrafts() throws Exception {
        JsonNode campaign = campaignInReview();
        ok(post(path(campaign) + "/plan/reopening"), null);
        Map<String, Object> brief = brief();
        brief.put("program", "Undergraduate Studies");
        brief.put("audience", "High school seniors");

        JsonNode updated = ok(put(path(campaign) + "/brief"), brief);

        assertThat(updated.path("plan").path("channels")).hasSize(5);
        assertThat(updated.path("assets")).isEmpty();
    }

    private static Map<String, Object> plan(String channel, int budget, boolean selected) {
        return Map.of("channels", List.of(Map.of("channel", channel, "budget", budget, "selected", selected)));
    }

    private static int registrations(JsonNode campaign) {
        return campaign.path("plan").path("summary").path("estimatedRegistrations").asInt();
    }

    private static JsonNode channel(JsonNode plan, String channel) {
        for (JsonNode item : plan.path("channels")) {
            if (item.path("channel").asText().equals(channel)) {
                return item;
            }
        }
        throw new AssertionError("No channel " + channel);
    }
}
