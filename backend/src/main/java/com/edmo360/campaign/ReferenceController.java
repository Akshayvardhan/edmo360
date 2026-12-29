package com.edmo360.campaign;

import com.edmo360.compliance.ComplianceRules;
import com.edmo360.config.LlmProperties;
import com.edmo360.planning.PlanningAssumptions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The rules and assumptions the server works with, so the interface can show them instead of repeating them. */
@RestController
@RequestMapping("/api/reference")
public class ReferenceController {

    /** @param aiEnabled whether an LLM key is configured; the key itself never leaves the server */
    public record Reference(PlanningAssumptions planning, ComplianceRules compliance, boolean aiEnabled) {
    }

    private final Reference reference;

    public ReferenceController(PlanningAssumptions planning, ComplianceRules compliance, LlmProperties llm) {
        this.reference = new Reference(planning, compliance, llm.isConfigured());
    }

    @GetMapping
    public Reference get() {
        return reference;
    }
}
