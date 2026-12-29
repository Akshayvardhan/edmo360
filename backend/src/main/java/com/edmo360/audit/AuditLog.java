package com.edmo360.audit;

import com.edmo360.auth.User;
import com.edmo360.campaign.Campaign;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

/** One line of history. It has no setters, and database triggers reject updates and deletes. */
@Entity
@Immutable
@Table(name = "audit_logs")
public class AuditLog {

    static final int MAX_DETAILS = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Campaign campaign;

    @Enumerated(EnumType.STRING)
    private AuditAction action;

    private String details;
    private Instant createdAt;

    protected AuditLog() {
    }

    AuditLog(User user, Campaign campaign, AuditAction action, String details, Instant createdAt) {
        this.user = user;
        this.campaign = campaign;
        this.action = action;
        this.details = details.length() > MAX_DETAILS ? details.substring(0, MAX_DETAILS - 1) + "…" : details;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Campaign getCampaign() {
        return campaign;
    }

    public AuditAction getAction() {
        return action;
    }

    public String getDetails() {
        return details;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
