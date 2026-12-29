package com.edmo360.campaign;

import com.edmo360.audit.AuditAction;
import com.edmo360.audit.AuditService;
import com.edmo360.auth.User;
import com.edmo360.campaign.dto.CampaignView;
import com.edmo360.campaign.dto.CampaignView.Requirement;
import com.edmo360.common.DomainException;
import com.edmo360.common.TimeSource;
import com.edmo360.planning.PlanLine;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** The final gate. The launch is simulated: it records what would go live and contacts no ad platform. */
@Service
public class LaunchService {

    private final CampaignService campaigns;
    private final CampaignViews views;
    private final AuditService audit;
    private final TimeSource time;

    public LaunchService(CampaignService campaigns, CampaignViews views, AuditService audit, TimeSource time) {
        this.campaigns = campaigns;
        this.views = views;
        this.audit = audit;
        this.time = time;
    }

    @Transactional
    public CampaignView launch(UUID id, User user) {
        Campaign campaign = campaigns.load(id);
        if (campaign.getStatus() == CampaignStatus.LAUNCHED) {
            throw DomainException.conflict("ALREADY_LAUNCHED", "This campaign has already been launched.");
        }
        List<Requirement> unmet = views.view(campaign).readiness().requirements().stream()
                .filter(requirement -> !requirement.met()).toList();
        if (!unmet.isEmpty()) {
            audit.recordRefusal(user, campaign, AuditAction.LAUNCH_BLOCKED, "Not met: "
                    + unmet.stream().map(Requirement::label).collect(Collectors.joining(", ")));
            throw DomainException.blocked("NOT_READY", "The campaign is not ready to launch.",
                    unmet.stream().map(Requirement::detail).toList());
        }
        campaign.launch(user, time.now());
        List<PlanLine> lines = campaign.selectedLines();
        audit.record(user, campaign, AuditAction.CAMPAIGN_LAUNCHED, "Simulated launch on "
                + lines.stream().map(line -> line.channel().label()).collect(Collectors.joining(", ")));
        return views.view(campaign);
    }
}
