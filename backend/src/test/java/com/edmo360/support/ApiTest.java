package com.edmo360.support;

import com.edmo360.demo.DemoDataSeeder;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base for tests that use the real HTTP layer, security filters, migrations and a real PostgreSQL.
 * Each test creates its own campaign, because the audit log cannot be cleared.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class ApiTest {

    protected static final String PASSWORD = "test-password-1";
    protected static final String MANAGER = DemoDataSeeder.MANAGER_EMAIL;
    protected static final String ADVISOR = DemoDataSeeder.ADVISOR_EMAIL;

    private static final EmbeddedPostgres DATABASE = startDatabase();

    private final Map<String, String> tokens = new HashMap<>();

    @Autowired
    protected MockMvc http;

    @Autowired
    protected ObjectMapper json;

    @DynamicPropertySource
    static void settings(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> DATABASE.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "");
        registry.add("edmo.demo.enabled", () -> "true");
        registry.add("edmo.demo.password", () -> PASSWORD);
        registry.add("edmo.llm.api-key", () -> "");
    }

    private static EmbeddedPostgres startDatabase() {
        try {
            return EmbeddedPostgres.start();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    protected String tokenFor(String email) throws Exception {
        String body = http.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", PASSWORD))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("token").asText();
    }

    protected ResultActions send(String email, MockHttpServletRequestBuilder request, Object body) throws Exception {
        if (!tokens.containsKey(email)) {
            tokens.put(email, tokenFor(email));
        }
        request.header("Authorization", "Bearer " + tokens.get(email));
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return http.perform(request);
    }

    /** Sends as the Marketing Manager and expects success. */
    protected JsonNode ok(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return json.readTree(send(MANAGER, request, body).andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString());
    }

    protected Map<String, Object> brief() {
        Map<String, Object> brief = new LinkedHashMap<>();
        brief.put("eventType", "WEBINAR");
        brief.put("program", "Online MBA");
        brief.put("title", "Online MBA Admissions Webinar");
        brief.put("eventDate", LocalDate.now().plusDays(60).toString());
        brief.put("eventTime", "18:00");
        brief.put("audience", "Working professionals aged 22-35");
        brief.put("registrationGoal", 500);
        brief.put("paidBudget", 4000);
        return brief;
    }

    protected JsonNode createCampaign() throws Exception {
        return ok(post("/api/campaigns"), brief());
    }

    /** A campaign with an approved plan and drafted assets. */
    protected JsonNode campaignInReview() throws Exception {
        return ok(post(path(createCampaign()) + "/plan/approval"), null);
    }

    protected JsonNode approveAllAssets(JsonNode campaign) throws Exception {
        JsonNode latest = campaign;
        for (JsonNode asset : campaign.path("assets")) {
            latest = ok(post(assetPath(campaign, asset) + "/approval"), Map.of("revision", asset.path("revision").asInt()));
        }
        return latest;
    }

    protected JsonNode reload(JsonNode campaign) throws Exception {
        return ok(get(path(campaign)), null);
    }

    protected ResultActions editAsset(JsonNode campaign, JsonNode asset, Map<String, Object> changes) throws Exception {
        Map<String, Object> request = new LinkedHashMap<>();
        for (String field : new String[]{"revision", "headline", "primaryText", "description", "callToAction", "benefits", "formFields"}) {
            request.put(field, asset.get(field));
        }
        request.putAll(changes);
        return send(MANAGER, put(assetPath(campaign, asset)), request);
    }

    protected static JsonNode asset(JsonNode campaign, String typeOrChannel) {
        for (JsonNode asset : campaign.path("assets")) {
            if (asset.path("type").asText().equals(typeOrChannel) || asset.path("channel").asText().equals(typeOrChannel)) {
                return asset;
            }
        }
        throw new AssertionError("No asset " + typeOrChannel);
    }

    protected static String path(JsonNode campaign) {
        return "/api/campaigns/" + campaign.path("id").asText();
    }

    protected static String assetPath(JsonNode campaign, JsonNode asset) {
        return path(campaign) + "/assets/" + asset.path("id").asText();
    }
}
