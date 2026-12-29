package com.edmo360.audit;

import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.UUID;

/** Every part is optional. The end of the range is exclusive. */
public record AuditFilter(UUID campaignId, UUID userId, AuditAction action, Instant from, Instant to) {

    Specification<AuditLog> toSpecification() {
        Specification<AuditLog> spec = (log, query, cb) -> cb.conjunction();
        if (campaignId != null) {
            spec = spec.and((log, query, cb) -> cb.equal(log.get("campaign").get("id"), campaignId));
        }
        if (userId != null) {
            spec = spec.and((log, query, cb) -> cb.equal(log.get("user").get("id"), userId));
        }
        if (action != null) {
            spec = spec.and((log, query, cb) -> cb.equal(log.get("action"), action));
        }
        if (from != null) {
            spec = spec.and((log, query, cb) -> cb.greaterThanOrEqualTo(log.get("createdAt"), from));
        }
        if (to != null) {
            spec = spec.and((log, query, cb) -> cb.lessThan(log.get("createdAt"), to));
        }
        return spec;
    }
}
