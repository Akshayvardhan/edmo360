package com.edmo360.campaign;

import com.edmo360.support.ApiTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApprovalAndLaunchApiTest extends ApiTest {

    private static final Map<String, Object> CONFIRMED = Map.of("confirmed", true);

    @Autowired
    private JdbcTemplate sql;

    @Test
    void googleHeadlineOverTheLimitBlocksApproval() throws Exception {
        assertApprovalBlocked(Map.of("headline", "x".repeat(31)), "31/30 characters");
    }

    @Test
    void googleDescriptionOverTheLimitBlocksApproval() throws Exception {
        assertApprovalBlocked(Map.of("description", "x".repeat(91)), "91/90 characters");
    }

    @Test
    void promisingAdmissionBlocksApproval() throws Exception {
        assertApprovalBlocked(Map.of("headline", "Guaranteed MBA admission"), "promises admission");
    }

    @Test
    void guaranteeingAnOutcomeBlocksApproval() throws Exception {
        assertApprovalBlocked(Map.of("description", "A guaranteed job after graduation."), "guarantees a result");
    }

    @Test
    void aFormWithoutEmailConsentCannotBeApproved() throws Exception {
        JsonNode campaign = campaignInReview();
        JsonNode form = asset(campaign, "REGISTRATION_FORM");
        List<JsonNode> fields = new ArrayList<>();
        form.path("formFields").forEach(field -> {
            if (!field.path("key").asText().equals("emailConsent")) {
                fields.add(field);
            }
        });
        editAsset(campaign, form, Map.of("formFields", fields)).andExpect(status().isOk());

        approve(campaign, asset(reload(campaign), "REGISTRATION_FORM")).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.reasons[0]", containsString("consent")));
    }

    @Test
    void launchIsBlockedWhileAnAssetIsUnapproved() throws Exception {
        JsonNode campaign = campaignInReview();
        JsonNode last = campaign.path("assets").get(campaign.path("assets").size() - 1);
        for (JsonNode asset : campaign.path("assets")) {
            if (asset != last) {
                approve(campaign, asset).andExpect(status().isOk());
            }
        }

        send(MANAGER, post(path(campaign) + "/launch"), CONFIRMED).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NOT_READY"));

        assertThat(reload(campaign).path("status").asText()).isEqualTo("IN_REVIEW");
        assertThat(actions(campaign)).contains("LAUNCH_BLOCKED");
    }

    @Test
    void launchIsBlockedBeforeThePlanIsApproved() throws Exception {
        JsonNode campaign = createCampaign();

        send(MANAGER, post(path(campaign) + "/launch"), CONFIRMED).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void launchSucceedsWhenEveryAssetIsApprovedAndRecordsWhatWentLive() throws Exception {
        JsonNode campaign = campaignInReview();
        JsonNode ready = approveAllAssets(campaign);
        assertThat(ready.path("readiness").path("ready").asBoolean()).isTrue();

        ok(post(path(campaign) + "/launch"), CONFIRMED);

        JsonNode launched = reload(campaign);
        assertThat(launched.path("status").asText()).isEqualTo("LAUNCHED");
        assertThat(launched.path("launch").path("launchedAt").asText()).isNotBlank();
        assertThat(launched.path("launch").path("channels")).hasSize(6);
        assertThat(launched.path("launch").path("totalBudget").decimalValue()).isEqualByComparingTo("4000");

        send(MANAGER, post(path(campaign) + "/launch"), CONFIRMED).andExpect(status().isConflict());
        editAsset(launched, asset(launched, "EMAIL"), Map.of("headline", "Too late")).andExpect(status().isConflict());
    }

    @Test
    void launchNeedsAnExplicitConfirmation() throws Exception {
        JsonNode campaign = campaignInReview();
        approveAllAssets(campaign);

        send(MANAGER, post(path(campaign) + "/launch"), Map.of("confirmed", false)).andExpect(status().isBadRequest());
        assertThat(reload(campaign).path("status").asText()).isEqualTo("IN_REVIEW");
    }

    @Test
    void editingAnApprovedAssetWithdrawsItsApproval() throws Exception {
        JsonNode campaign = campaignInReview();
        JsonNode email = asset(campaign, "EMAIL");
        approve(campaign, email).andExpect(status().isOk());

        editAsset(campaign, email, Map.of("headline", "A new subject line")).andExpect(status().isOk());

        assertThat(asset(reload(campaign), "EMAIL").path("state").asText()).isEqualTo("PENDING");
    }

    @Test
    void anOldRevisionCannotBeApprovedOrOverwritten() throws Exception {
        JsonNode campaign = campaignInReview();
        JsonNode email = asset(campaign, "EMAIL");
        editAsset(campaign, email, Map.of("headline", "Changed by a colleague")).andExpect(status().isOk());

        approve(campaign, email).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("STALE_REVISION"));
        editAsset(campaign, email, Map.of("headline", "My older edit")).andExpect(status().isConflict());
    }

    @Test
    void regeneratingWritesNewCopy() throws Exception {
        JsonNode campaign = campaignInReview();
        JsonNode meta = asset(campaign, "META_ADS");

        JsonNode after = ok(post(assetPath(campaign, meta) + "/regeneration"), null);

        assertThat(asset(after, "META_ADS").path("headline").asText()).isNotEqualTo(meta.path("headline").asText());
        assertThat(asset(after, "META_ADS").path("revision").asInt()).isEqualTo(2);
    }

    @Test
    void theAuditLogRecordsTheWholeWorkflowWithUserAndTime() throws Exception {
        JsonNode campaign = createCampaign();
        ok(put(path(campaign) + "/plan"), Map.of("channels",
                List.of(Map.of("channel", "META_ADS", "budget", 900, "selected", true))));
        JsonNode inReview = ok(post(path(campaign) + "/plan/approval"), null);
        JsonNode email = asset(inReview, "EMAIL");
        editAsset(inReview, email, Map.of("headline", "Join our MBA webinar")).andExpect(status().isOk());
        ok(post(assetPath(inReview, email) + "/regeneration"), null);
        approveAllAssets(reload(campaign));
        ok(post(path(campaign) + "/launch"), CONFIRMED);

        assertThat(actions(campaign)).contains("CAMPAIGN_CREATED", "RECOMMENDATIONS_GENERATED", "BUDGET_CHANGED",
                "PLAN_APPROVED", "ASSETS_GENERATED", "ASSET_EDITED", "ASSET_REGENERATED", "ASSET_APPROVED", "CAMPAIGN_LAUNCHED");
        JsonNode latest = ok(get("/api/audit").param("campaignId", campaign.path("id").asText()), null).path("entries").get(0);
        assertThat(latest.path("action").asText()).isEqualTo("CAMPAIGN_LAUNCHED");
        assertThat(latest.path("userName").asText()).isEqualTo("Priya Nair");
        assertThat(latest.path("createdAt").asText()).isNotBlank();
    }

    @Test
    void auditEntriesCanBeFilteredByActionAndDate() throws Exception {
        String id = campaignInReview().path("id").asText();

        assertThat(ok(get("/api/audit").param("campaignId", id).param("action", "PLAN_APPROVED"), null)
                .path("entries")).hasSize(1);
        assertThat(ok(get("/api/audit").param("campaignId", id).param("to", "2020-01-01T00:00:00Z"), null)
                .path("entries")).isEmpty();
        send(MANAGER, get("/api/audit").param("action", "NOT_AN_ACTION"), null).andExpect(status().isBadRequest());
    }

    @Test
    void theDatabaseRefusesToChangeHistory() throws Exception {
        createCampaign();

        assertThatThrownBy(() -> sql.update("UPDATE audit_logs SET details = 'rewritten'")).hasMessageContaining("append-only");
        assertThatThrownBy(() -> sql.update("DELETE FROM audit_logs")).hasMessageContaining("append-only");
    }

    /** Saves the bad copy, tries to approve it, and expects the refusal to be explained and logged. */
    private void assertApprovalBlocked(Map<String, Object> badCopy, String expectedReason) throws Exception {
        JsonNode campaign = campaignInReview();
        editAsset(campaign, asset(campaign, "GOOGLE_SEARCH"), badCopy).andExpect(status().isOk());
        JsonNode edited = asset(reload(campaign), "GOOGLE_SEARCH");
        assertThat(edited.path("state").asText()).isEqualTo("BLOCKED");

        approve(campaign, edited).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("COMPLIANCE_FAILED"))
                .andExpect(jsonPath("$.reasons[0]", containsString(expectedReason)));

        assertThat(actions(campaign)).contains("ASSET_APPROVAL_BLOCKED").doesNotContain("ASSET_APPROVED");
    }

    private org.springframework.test.web.servlet.ResultActions approve(JsonNode campaign, JsonNode asset) throws Exception {
        return send(MANAGER, post(assetPath(campaign, asset) + "/approval"), Map.of("revision", asset.path("revision").asInt()));
    }

    private List<String> actions(JsonNode campaign) throws Exception {
        return ok(get("/api/audit").param("campaignId", campaign.path("id").asText()).param("size", "100"), null)
                .path("entries").findValuesAsText("action");
    }
}
