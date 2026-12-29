package com.edmo360.campaign;

import com.edmo360.auth.User;
import com.edmo360.campaign.dto.CampaignView;
import com.edmo360.campaign.dto.CampaignView.ApprovalProgress;
import com.edmo360.campaign.dto.CampaignView.Asset;
import com.edmo360.campaign.dto.CampaignView.Health;
import com.edmo360.campaign.dto.CampaignView.HealthStatus;
import com.edmo360.campaign.dto.CampaignView.Readiness;
import com.edmo360.campaign.dto.CampaignView.Requirement;
import com.edmo360.campaign.dto.CampaignView.ReviewState;
import com.edmo360.common.TimeSource;
import com.edmo360.compliance.CheckResult;
import com.edmo360.compliance.ComplianceChecker;
import com.edmo360.generation.CopyFormat;
import com.edmo360.planning.Brief;
import com.edmo360.planning.Estimates;
import com.edmo360.planning.PlanAnalyzer;
import com.edmo360.planning.PlanSummary;
import com.edmo360.planning.PlanWarning;
import com.edmo360.planning.PlanningAssumptions;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Reads a campaign and works out everything derived from it: totals, check results, launch readiness and health.
 * None of this is stored, so it cannot go stale. The approval and launch gates use the same results as the screens.
 */
@Component
public class CampaignViews {

    private static final DateTimeFormatter EVENT_DATE = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US);

    private final PlanAnalyzer analyzer;
    private final ComplianceChecker checker;
    private final PlanningAssumptions assumptions;
    private final TimeSource time;

    public CampaignViews(PlanAnalyzer analyzer, ComplianceChecker checker, PlanningAssumptions assumptions, TimeSource time) {
        this.analyzer = analyzer;
        this.checker = checker;
        this.assumptions = assumptions;
        this.time = time;
    }

    public CampaignView view(Campaign campaign) {
        Brief brief = campaign.getBrief().toBrief();
        PlanSummary summary = summarize(campaign);
        List<Asset> assets = campaign.getAssets().stream()
                .sorted(Comparator.comparing(CampaignAsset::getType)
                        .thenComparing(CampaignAsset::getChannel, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::asset).toList();
        ApprovalProgress approvals = progress(assets);
        Readiness readiness = readiness(campaign, assets, approvals);

        return new CampaignView(campaign.getId(), campaign.getTitle(), campaign.getStatus(),
                campaign.getCreatedBy().getFullName(), campaign.getCreatedAt(), campaign.getUpdatedAt(),
                new CampaignView.Brief(brief.eventType(), brief.program(), brief.eventDate(), brief.eventTime(),
                        brief.audience(), brief.registrationGoal(), brief.budget()),
                daysToEvent(campaign),
                new CampaignView.Plan(summary, recommendations(campaign), name(campaign.getPlanApprovedBy()),
                        campaign.getPlanApprovedAt()),
                assets, approvals, readiness, health(campaign, summary, approvals), launch(campaign.getLaunch()));
    }

    PlanSummary summarize(Campaign campaign) {
        CampaignBrief brief = campaign.getBrief();
        return analyzer.analyze(brief.getPaidBudget(), brief.getRegistrationGoal(), campaign.planLines(),
                daysToEvent(campaign));
    }

    List<CheckResult> check(CampaignAsset asset) {
        return checker.check(asset.toContent());
    }

    private long daysToEvent(Campaign campaign) {
        return ChronoUnit.DAYS.between(time.today(), campaign.getBrief().getEventDate());
    }

    private List<CampaignView.Recommendation> recommendations(Campaign campaign) {
        BigDecimal goal = BigDecimal.valueOf(campaign.getBrief().getRegistrationGoal());
        return campaign.getRecommendations().stream().map(r -> {
            int estimate = r.toPlanLine().estimatedRegistrations();
            return new CampaignView.Recommendation(r.getChannel(), r.getAudience(), r.getObjective(), r.getRationale(),
                    assumptions.profile(r.getChannel()).basis(), r.getCostPerRegistration(), r.getRecommendedBudget(),
                    r.getBudget(), r.isSelected(), estimate, Estimates.percentOf(BigDecimal.valueOf(estimate), goal));
        }).toList();
    }

    private Asset asset(CampaignAsset a) {
        List<CheckResult> checks = check(a);
        // Checked first: if the rules get stricter later, an earlier approval does not hide the failure.
        ReviewState state = !ComplianceChecker.passes(checks) ? ReviewState.BLOCKED
                : a.isApproved() ? ReviewState.APPROVED : ReviewState.PENDING;
        List<CampaignView.Field> fields = a.getForm() == null ? null : a.getForm().getFields().stream()
                .map(f -> new CampaignView.Field(f.getKey(), f.getLabel(), f.getType(), f.isRequired())).toList();
        return new Asset(a.getId(), a.getType(), a.getChannel(), a.getName(), a.getHeadline(), a.getPrimaryText(),
                a.getDescription(), a.getCallToAction(), a.getAudience(), a.getObjective(), List.copyOf(a.getBenefits()),
                fields, state, a.getGenerator(), a.getRevision(), name(a.getApprovedBy()), a.getApprovedAt(),
                a.getUpdatedAt(), checks);
    }

    private static ApprovalProgress progress(List<Asset> assets) {
        return new ApprovalProgress(count(assets, ReviewState.APPROVED), count(assets, ReviewState.PENDING),
                count(assets, ReviewState.BLOCKED), assets.size());
    }

    private static int count(List<Asset> assets, ReviewState state) {
        return (int) assets.stream().filter(asset -> asset.state() == state).count();
    }

    private Readiness readiness(Campaign campaign, List<Asset> assets, ApprovalProgress approvals) {
        boolean planApproved = campaign.getStatus() != CampaignStatus.PLANNING;
        int expected = campaign.selectedLines().size() + 2; // one ad per channel, the landing page and the form
        boolean allApproved = planApproved && approvals.approved() == expected && assets.size() == expected;
        boolean compliant = planApproved && !assets.isEmpty() && approvals.blocked() == 0;
        boolean consent = assets.stream()
                .filter(asset -> asset.type() == CopyFormat.Type.REGISTRATION_FORM)
                .flatMap(asset -> asset.checks().stream())
                .anyMatch(check -> check.code().equals("EMAIL_CONSENT") && !check.isFailed());
        boolean upcoming = campaign.getStatus() == CampaignStatus.LAUNCHED || daysToEvent(campaign) >= 0;

        List<Requirement> requirements = List.of(
                new Requirement("PLAN_APPROVED", "Campaign plan is approved", planApproved,
                        planApproved ? "Channels and budgets are locked" : "Review and approve the plan first"),
                new Requirement("ASSETS_APPROVED", "Every asset is approved", allApproved,
                        planApproved ? approvals.approved() + " of " + expected + " assets approved" : "Assets are created after plan approval"),
                new Requirement("COMPLIANCE_PASSED", "Every mandatory check passes", compliant,
                        !planApproved ? "Checks run once assets exist"
                                : approvals.blocked() == 0 ? "No failed checks"
                                : approvals.blocked() + (approvals.blocked() == 1 ? " asset has" : " assets have") + " failed checks"),
                new Requirement("EMAIL_CONSENT", "Registration form asks for email consent", consent,
                        consent ? "Required consent checkbox is present"
                                : planApproved ? "Add a required consent checkbox to the form" : "The form is created after plan approval"),
                new Requirement("EVENT_UPCOMING", "Event has not taken place", upcoming,
                        upcoming ? "Event date is " + EVENT_DATE.format(campaign.getBrief().getEventDate()) : "The event date has passed"));
        return new Readiness(requirements.stream().allMatch(Requirement::met), requirements);
    }

    private Health health(Campaign campaign, PlanSummary summary, ApprovalProgress approvals) {
        List<String> blockers = new ArrayList<>();
        summary.warnings().stream().filter(PlanWarning::blocking).map(PlanWarning::message).forEach(blockers::add);
        if (approvals.blocked() > 0) {
            blockers.add(approvals.blocked() + (approvals.blocked() == 1 ? " asset fails" : " assets fail")
                    + " a mandatory compliance check.");
        }
        if (campaign.getStatus() != CampaignStatus.LAUNCHED && daysToEvent(campaign) < 0) {
            blockers.add("The event date has passed.");
        }
        if (!blockers.isEmpty()) {
            return new Health(HealthStatus.BLOCKED, blockers);
        }
        List<String> concerns = summary.warnings().stream()
                // Once launched, a short lead time is no longer something to act on.
                .filter(w -> campaign.getStatus() != CampaignStatus.LAUNCHED || w.code() != PlanWarning.Code.SHORT_LEAD_TIME)
                .map(PlanWarning::message).toList();
        return concerns.isEmpty()
                ? new Health(HealthStatus.HEALTHY, List.of("The plan meets its goal within budget and no checks fail."))
                : new Health(HealthStatus.NEEDS_ATTENTION, concerns);
    }

    private static CampaignView.Launch launch(CampaignLaunch launch) {
        return launch == null ? null : new CampaignView.Launch(launch.getLaunchedAt(), name(launch.getLaunchedBy()),
                launch.getTotalBudget(), launch.getEstimatedRegistrations(), launch.getChannels().stream()
                .map(c -> new CampaignView.LaunchedChannel(c.getChannel(), c.getBudget(), c.getEstimatedRegistrations()))
                .toList());
    }

    private static String name(User user) {
        return user == null ? null : user.getFullName();
    }
}
