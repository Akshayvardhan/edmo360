package com.edmo360.config;

import com.edmo360.compliance.ComplianceChecker;
import com.edmo360.compliance.ComplianceRules;
import com.edmo360.generation.FallbackTextGenerator;
import com.edmo360.generation.LlmGenerator;
import com.edmo360.generation.TemplateGenerator;
import com.edmo360.generation.TextGenerator;
import com.edmo360.planning.BudgetOptimizer;
import com.edmo360.planning.PlanAnalyzer;
import com.edmo360.planning.PlanningAssumptions;
import com.edmo360.planning.RecommendationEngine;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;

/**
 * Wires the framework-free parts: planning, compliance and text generation.
 * They are plain Java, so their tests run without starting Spring.
 */
@Configuration
public class EngineConfig {

    @Bean
    PlanningAssumptions planningAssumptions(ObjectMapper json) throws IOException {
        return read(json, "planning-assumptions.json", PlanningAssumptions.class);
    }

    @Bean
    ComplianceRules complianceRules(ObjectMapper json) throws IOException {
        return read(json, "compliance-rules.json", ComplianceRules.class);
    }

    @Bean
    RecommendationEngine recommendationEngine(PlanningAssumptions assumptions) {
        return new RecommendationEngine(assumptions);
    }

    @Bean
    PlanAnalyzer planAnalyzer(PlanningAssumptions assumptions) {
        return new PlanAnalyzer(assumptions);
    }

    @Bean
    BudgetOptimizer budgetOptimizer(PlanningAssumptions assumptions) {
        return new BudgetOptimizer(assumptions);
    }

    @Bean
    ComplianceChecker complianceChecker(ComplianceRules rules) {
        return new ComplianceChecker(rules);
    }

    @Bean
    TextGenerator textGenerator(ObjectMapper json, ComplianceRules rules, ComplianceChecker checker, LlmProperties llm) {
        TextGenerator templates = new TemplateGenerator(rules);
        if (!llm.isConfigured()) {
            return templates;
        }
        return new FallbackTextGenerator(
                new LlmGenerator(json, rules, checker, llm.baseUrl(), llm.model(), llm.apiKey()), templates);
    }

    private static <T> T read(ObjectMapper json, String resource, Class<T> type) throws IOException {
        try (InputStream in = new ClassPathResource(resource).getInputStream()) {
            return json.readValue(in, type);
        }
    }
}
