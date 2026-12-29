package com.edmo360.audit;

import java.util.List;

public record AuditPage(List<AuditEntry> entries, int page, int totalPages, long totalEntries) {
}
