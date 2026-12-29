package com.edmo360.generation;

import com.edmo360.compliance.ComplianceChecker;
import com.edmo360.planning.Channel;
import com.edmo360.support.TestData;
import com.fasterxml.jackson.databind.JsonNode;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Talks to a local stand-in for the provider, so it needs no key and no network. */
class LlmGeneratorTest {

    private static final GenerationRequest REQUEST =
            new GenerationRequest(TestData.mbaWebinar(), CopyFormat.ad(Channel.GOOGLE_SEARCH), 0);

    private HttpServer provider;
    private int status = 200;
    private String reply;
    private String authorization;
    private JsonNode received;

    @BeforeEach
    void startProvider() throws IOException {
        provider = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        provider.createContext("/v1/chat/completions", exchange -> {
            authorization = exchange.getRequestHeaders().getFirst("Authorization");
            received = TestData.JSON.readTree(exchange.getRequestBody());
            byte[] body = TestData.JSON.writeValueAsString(Map.of("choices",
                    List.of(Map.of("message", Map.of("content", reply))))).getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        provider.start();
    }

    @AfterEach
    void stopProvider() {
        provider.stop(0);
    }

    @Test
    void returnsTheModelsCopy() {
        reply = "{\"headline\":\"Online MBA Webinar\",\"primaryText\":\"Ask us anything.\","
                + "\"description\":\"Free webinar on Jan 14.\",\"callToAction\":\"Register\"}";

        GeneratedCopy copy = generator().generate(REQUEST);

        assertThat(copy.headline()).isEqualTo("Online MBA Webinar");
        assertThat(copy.generator()).isEqualTo(GeneratedCopy.Generator.LLM);
        assertThat(authorization).isEqualTo("Bearer test-key");
        assertThat(received.path("model").asText()).isEqualTo("test-model");
    }

    @Test
    void rejectsModelCopyThatBreaksTheRules() {
        reply = "{\"headline\":\"Guaranteed MBA admission\",\"primaryText\":\"Text\","
                + "\"description\":\"Free webinar\",\"callToAction\":\"Register\"}";

        assertThatThrownBy(() -> generator().generate(REQUEST))
                .isInstanceOf(TextGenerationException.class).hasMessageContaining("NO_ADMISSION_PROMISE");
    }

    @Test
    void reportsProviderErrorsAndUnreadableReplies() {
        reply = "Sorry, here is some prose instead";
        assertThatThrownBy(() -> generator().generate(REQUEST)).isInstanceOf(TextGenerationException.class);

        status = 503;
        assertThatThrownBy(() -> generator().generate(REQUEST))
                .isInstanceOf(TextGenerationException.class).hasMessageContaining("503");
    }

    private LlmGenerator generator() {
        return new LlmGenerator(TestData.JSON, TestData.RULES, new ComplianceChecker(TestData.RULES),
                "http://" + provider.getAddress().getAddress().getHostAddress() + ":" + provider.getAddress().getPort() + "/v1",
                "test-model", "test-key");
    }
}
