package com.edmo360.campaign;

import com.edmo360.audit.AuditAction;
import com.edmo360.audit.AuditService;
import com.edmo360.auth.User;
import com.edmo360.campaign.dto.CampaignView;
import com.edmo360.campaign.dto.PlanUpdateRequest;
import com.edmo360.common.DomainException;
import com.edmo360.common.TimeSource;
import com.edmo360.planning.BudgetOptimizer;
import com.edmo360.planning.Optimization;
import com.edmo360.planning.PlanSummary;
import com.edmo360.planning.PlanWarning;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Budgets, channel selection, optimization and the plan approval gate. */
@Service
public class PlanService {

    private static final String LOCKED = "The plan is approved and locked. Reopen it to make changes.";

    private final CampaignService campaigns;
    private final CampaignViews views;
    private final AssetService assets;
    private final BudgetOptimizer optimizer;
    private final AuditService audit;
    private final TimeSource time;

    public PlanService(CampaignService campaigns, CampaignViews views, AssetService assets, BudgetOptimizer optimizer,
                       AuditService audit, TimeSource time) {
        this.campaigns = campaigns;
        this.views = views;
        this.assets = assets;
        this.optimizer = optimizer;
        this.audit = audit;
        this.time = time;
    }

    @Transactional
    public CampaignView update(UUID id, List<PlanUpdateRequest.Item> items, User user) {
        Campaign campaign = loadOpenPlan(id);
        List<String> budgetChanges = new ArrayList<>();
        List<String> channelChanges = new ArrayList<>();
        for (PlanUpdateRequest.Item item : items) {
            CampaignRecommendation target = campaign.getRecommendations().stream()
                    .filter(r -> r.getChannel() == item.channel()).findFirst()
                    .orElseThrow(() -> DomainException.notFound(item.channel().label() + " is not part of this plan."));
            if (target.getBudget().compareTo(item.budget()) != 0) {
                budgetChanges.add(item.channel().label() + " $" + plain(target.getBudget()) + " to $" + plain(item.budget()));
                target.setBudget(item.budget());
            }
            if (target.isSelected() != item.selected()) {
                channelChanges.add(item.channel().label() + (item.selected() ? " added" : " removed"));
                target.setSelected(item.selected());
            }
        }
        if (!budgetChanges.isEmpty()) {
            audit.record(user, campaign, AuditAction.BUDGET_CHANGED, String.join("; ", budgetChanges));
        }
        if (!channelChanges.isEmpty()) {
            audit.record(user, campaign, AuditAction.CHANNELS_CHANGED, String.join("; ", channelChanges));
        }
        if (!budgetChanges.isEmpty() || !channelChanges.isEmpty()) {
            campaign.touch(time.now());
        }
        return views.view(campaign);
    }

    /** A preview. It changes nothing. */
    @Transactional(readOnly = true)
    public Optimization previewOptimization(UUID id) {
        return optimize(loadOpenPlan(id));
    }

    @Transactional
    public CampaignView applyOptimization(UUID id, User user) {
        Campaign campaign = loadOpenPlan(id);
        Optimization result = optimize(campaign);
        campaign.getRecommendations().stream().filter(CampaignRecommendation::isSelected)
                .forEach(r -> r.setBudget(result.budgetFor(r.getChannel())));
        campaign.touch(time.now());
        audit.record(user, campaign, AuditAction.BUDGET_OPTIMIZED, "Estimated registrations "
                + result.registrationsBefore() + " to " + result.registrationsAfter()
                + ", spend $" + plain(result.spendBefore()) + " to $" + plain(result.spendAfter()));
        return views.view(campaign);
    }

    @Transactional
    public CampaignView approve(UUID id, User user) {
        Campaign campaign = loadOpenPlan(id);
        PlanSummary summary = views.summarize(campaign);
        if (!summary.canBeApproved()) {
            throw DomainException.blocked("PLAN_NOT_APPROVABLE", "The plan cannot be approved yet.",
                    summary.warnings().stream().filter(PlanWarning::blocking).map(PlanWarning::message).toList());
        }
        campaign.approvePlan(user, time.now());
        audit.record(user, campaign, AuditAction.PLAN_APPROVED, campaign.selectedLines().size() + " channels, $"
                + plain(summary.selectedBudget()) + ", " + summary.estimatedRegistrations() + " estimated registrations");
        assets.generateMissing(campaign, user);
        return views.view(campaign);
    }

    /** Unlocks the plan. Drafts are kept: the next approval adds or removes only what the new plan requires. */
    @Transactional
    public CampaignView reopen(UUID id, User user) {
        Campaign campaign = campaigns.load(id);
        campaign.requireStatus(CampaignStatus.IN_REVIEW, campaign.getStatus() == CampaignStatus.LAUNCHED
                ? "A launched campaign cannot be changed." : "The plan is already open.");
        campaign.reopenPlan(time.now());
        audit.record(user, campaign, AuditAction.PLAN_REOPENED, "Plan approval withdrawn so the plan can change");
        return views.view(campaign);
    }

    private Optimization optimize(Campaign campaign) {
        if (campaign.selectedLines().isEmpty()) {
            throw DomainException.blocked("NO_CHANNELS", "Select at least one channel before optimizing.", List.of());
        }
        return optimizer.optimize(campaign.getBrief().getPaidBudget(), campaign.planLines());
    }

    private Campaign loadOpenPlan(UUID id) {
        Campaign campaign = campaigns.load(id);
        campaign.requireStatus(CampaignStatus.PLANNING,
                campaign.getStatus() == CampaignStatus.LAUNCHED ? "A launched campaign cannot be changed." : LOCKED);
        return campaign;
    }

    private static String plain(BigDecimal amount) {
        return amount.stripTrailingZeros().scale() <= 0 ? amount.toBigInteger().toString() : amount.toPlainString();
    }
}
