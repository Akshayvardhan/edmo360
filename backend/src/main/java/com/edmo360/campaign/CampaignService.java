package com.edmo360.campaign;

import com.edmo360.audit.AuditAction;
import com.edmo360.audit.AuditService;
import com.edmo360.auth.User;
import com.edmo360.campaign.dto.CampaignView;
import com.edmo360.common.DomainException;
import com.edmo360.common.TimeSource;
import com.edmo360.planning.Brief;
import com.edmo360.planning.ChannelRecommendation;
import com.edmo360.planning.RecommendationEngine;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** Creates campaigns from briefs and generates their recommendations. */
@Service
public class CampaignService {

    private final CampaignRepository campaigns;
    private final CampaignViews views;
    private final RecommendationEngine engine;
    private final AuditService audit;
    private final TimeSource time;

    public CampaignService(CampaignRepository campaigns, CampaignViews views, RecommendationEngine engine,
                           AuditService audit, TimeSource time) {
        this.campaigns = campaigns;
        this.views = views;
        this.engine = engine;
        this.audit = audit;
        this.time = time;
    }

    @Transactional(readOnly = true)
    public List<CampaignView> findAll() {
        return campaigns.findAllByOrderByUpdatedAtDesc().stream().map(views::view).toList();
    }

    @Transactional(readOnly = true)
    public CampaignView find(UUID id) {
        return views.view(load(id));
    }

    @Transactional
    public CampaignView create(Brief brief, User user) {
        requireUpcoming(brief);
        Campaign campaign = new Campaign(brief, user, time.now());
        campaign.addRecommendations(engine.recommend(brief));
        campaigns.saveAndFlush(campaign);
        audit.record(user, campaign, AuditAction.CAMPAIGN_CREATED,
                "Goal of " + brief.registrationGoal() + " registrations with a $" + brief.budget().toPlainString() + " budget");
        auditRecommendations(user, campaign);
        return views.view(campaign);
    }

    /** A new brief makes the old recommendations and any drafted assets wrong, so both are replaced. */
    @Transactional
    public CampaignView updateBrief(UUID id, Brief brief, User user) {
        Campaign campaign = load(id);
        campaign.requireStatus(CampaignStatus.PLANNING, "The brief is locked after plan approval. Reopen the plan to change it.");
        requireUpcoming(brief);
        boolean hadAssets = !campaign.getAssets().isEmpty();
        campaign.getAssets().clear();
        campaign.updateBrief(brief, time.now());
        audit.record(user, campaign, AuditAction.BRIEF_UPDATED,
                hadAssets ? "Brief changed. Assets written for the old brief were removed" : "Brief changed");
        replaceRecommendations(campaign, user);
        return views.view(campaign);
    }

    @Transactional
    public CampaignView regenerateRecommendations(UUID id, User user) {
        Campaign campaign = load(id);
        campaign.requireStatus(CampaignStatus.PLANNING, "Recommendations are locked after plan approval. Reopen the plan to change them.");
        campaign.touch(time.now());
        replaceRecommendations(campaign, user);
        return views.view(campaign);
    }

    private void replaceRecommendations(Campaign campaign, User user) {
        campaign.getRecommendations().clear();
        campaigns.flush(); // Delete first: a channel can appear only once per campaign.
        campaign.addRecommendations(engine.recommend(campaign.getBrief().toBrief()));
        campaigns.flush();
        auditRecommendations(user, campaign);
    }

    private void auditRecommendations(User user, Campaign campaign) {
        audit.record(user, campaign, AuditAction.RECOMMENDATIONS_GENERATED,
                campaign.getRecommendations().size() + " channels: " + campaign.getRecommendations().stream()
                        .map(r -> r.getChannel().label()).collect(Collectors.joining(", ")));
    }

    private void requireUpcoming(Brief brief) {
        if (brief.eventDate().isBefore(time.today())) {
            throw DomainException.blocked("EVENT_IN_PAST", "The event date has passed. Choose a future date.", List.of());
        }
    }

    public Campaign load(UUID id) {
        return campaigns.findById(id).orElseThrow(() -> DomainException.notFound("This campaign does not exist."));
    }
}
