package com.edmo360.campaign;

import com.edmo360.auth.User;
import com.edmo360.auth.UserRepository;
import com.edmo360.support.ApiTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccessControlApiTest extends ApiTest {

    @Autowired
    private UserRepository users;

    @Test
    void marketingManagerCanUseThePlanner() throws Exception {
        assertThat(createCampaign().path("plan").path("channels")).hasSizeBetween(4, 6);
        send(MANAGER, get("/api/campaigns"), null).andExpect(status().isOk());
        send(MANAGER, get("/api/dashboard"), null).andExpect(status().isOk());
    }

    @Test
    void admissionsAdvisorIsForbiddenFromEveryPlannerEndpoint() throws Exception {
        JsonNode campaign = campaignInReview();
        JsonNode asset = campaign.path("assets").get(0);
        String path = path(campaign);
        String assetPath = assetPath(campaign, asset);

        // Bodies are valid, so a 403 here can only come from the role check.
        send(ADVISOR, post("/api/campaigns"), brief()).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        send(ADVISOR, post(assetPath + "/approval"), Map.of("revision", 1)).andExpect(status().isForbidden());
        send(ADVISOR, post(path + "/launch"), Map.of("confirmed", true)).andExpect(status().isForbidden());
        List<MockHttpServletRequestBuilder> others = List.of(
                get("/api/campaigns"), get(path), put(path + "/brief"), put(path + "/plan"),
                post(path + "/recommendations"), get(path + "/plan/optimization"), post(path + "/plan/optimization"),
                post(path + "/plan/approval"), post(path + "/plan/reopening"), put(assetPath),
                post(assetPath + "/regeneration"), get("/api/dashboard"), get("/api/audit"), get("/api/audit/users"),
                get("/api/reference"), get("/api/an-endpoint-added-later"));
        for (MockHttpServletRequestBuilder request : others) {
            send(ADVISOR, request, null).andExpect(status().isForbidden());
        }

        JsonNode after = reload(campaign);
        assertThat(after.path("status").asText()).isEqualTo("IN_REVIEW");
        assertThat(after.path("approvals").path("approved").asInt()).isZero();
    }

    @Test
    void admissionsAdvisorCanSeeTheirProfileAndTheEventCalendar() throws Exception {
        send(ADVISOR, get("/api/auth/me"), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMISSIONS_ADVISOR"));
        send(ADVISOR, get("/api/events"), null).andExpect(status().isOk());
    }

    @Test
    void requestsWithoutAValidTokenAreUnauthorized() throws Exception {
        http.perform(get("/api/campaigns")).andExpect(status().isUnauthorized());
        http.perform(get("/api/campaigns").header("Authorization", "Bearer not-a-token")).andExpect(status().isUnauthorized());

        String token = tokenFor(MANAGER);
        String tampered = token.substring(0, token.lastIndexOf('.') + 1) + "A".repeat(43);
        http.perform(get("/api/campaigns").header("Authorization", "Bearer " + tampered)).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameAnswer() throws Exception {
        for (String email : List.of(MANAGER, "nobody@example.edu")) {
            http.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsString(Map.of("email", email, "password", "wrong"))))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("The email or password is incorrect."));
        }
    }

    @Test
    void deactivatingAUserEndsTheirSession() throws Exception {
        String email = "marcus.webb@example.edu";
        String token = tokenFor(email);
        http.perform(get("/api/campaigns").header("Authorization", "Bearer " + token)).andExpect(status().isOk());

        User user = users.findByEmailIgnoreCase(email).orElseThrow();
        user.deactivate();
        users.save(user);

        http.perform(get("/api/campaigns").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
    }

    @Test
    void passwordsAreStoredAsBcryptHashes() {
        assertThat(users.findAll()).allSatisfy(user -> assertThat(user.getPasswordHash())
                .startsWith("$2a$").doesNotContain(PASSWORD));
    }
}
