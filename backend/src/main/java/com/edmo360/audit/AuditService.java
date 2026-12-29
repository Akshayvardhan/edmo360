package com.edmo360.audit;

import com.edmo360.auth.User;
import com.edmo360.campaign.Campaign;
import com.edmo360.common.TimeSource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");
    private static final int MAX_PAGE_SIZE = 100;

    private final AuditLogRepository logs;
    private final TimeSource time;

    public AuditService(AuditLogRepository logs, TimeSource time) {
        this.logs = logs;
        this.time = time;
    }

    /** Saved in the caller's transaction: the change and its history are stored together or not at all. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(User user, Campaign campaign, AuditAction action, String details) {
        logs.save(new AuditLog(user, campaign, action, details, time.now()));
    }

    /** Saved on its own, for refused actions whose own transaction is about to roll back. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordRefusal(User user, Campaign campaign, AuditAction action, String details) {
        logs.save(new AuditLog(user, campaign, action, details, time.now()));
    }

    @Transactional(readOnly = true)
    public AuditPage search(AuditFilter filter, int page, int size) {
        Page<AuditLog> result = logs.findAll(filter.toSpecification(),
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), NEWEST_FIRST));
        return new AuditPage(result.map(AuditEntry::of).getContent(), result.getNumber(),
                result.getTotalPages(), result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public List<AuditEntry> latest(int count) {
        return logs.findAll(PageRequest.of(0, count, NEWEST_FIRST)).map(AuditEntry::of).getContent();
    }
}
