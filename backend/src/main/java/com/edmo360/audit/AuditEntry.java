package com.edmo360.audit;

import java.time.Instant;
import java.util.UUID;

public record AuditEntry(Long id, UUID userId, String userName, AuditAction action, UUID campaignId,
                         String campaignTitle, String details, Instant createdAt) {

    static AuditEntry of(AuditLog log) {
        return new AuditEntry(log.getId(), log.getUser().getId(), log.getUser().getFullName(), log.getAction(),
                log.getCampaign().getId(), log.getCampaign().getTitle(), log.getDetails(), log.getCreatedAt());
    }
}
