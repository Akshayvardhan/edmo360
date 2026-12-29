package com.edmo360.campaign;

import com.edmo360.audit.AuditAction;
import com.edmo360.audit.AuditService;
import com.edmo360.auth.User;
import com.edmo360.campaign.dto.AssetEditRequest;
import com.edmo360.campaign.dto.CampaignView;
import com.edmo360.common.DomainException;
import com.edmo360.common.TimeSource;
import com.edmo360.compliance.CheckResult;
import com.edmo360.generation.CopyFormat;
import com.edmo360.generation.GeneratedCopy;
import com.edmo360.generation.GenerationRequest;
import com.edmo360.generation.TextGenerator;
import com.edmo360.planning.Brief;
import com.edmo360.planning.Channel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/** Drafts, edits, regenerates and approves campaign assets. */
@Service
public class AssetService {

    private final CampaignRepository repository;
    private final CampaignService campaigns;
    private final CampaignViews views;
    private final TextGenerator generator;
    private final AuditService audit;
    private final TimeSource time;

    public AssetService(CampaignRepository repository, CampaignService campaigns, CampaignViews views,
                        TextGenerator generator, AuditService audit, TimeSource time) {
        this.repository = repository;
        this.campaigns = campaigns;
        this.views = views;
        this.generator = generator;
        this.audit = audit;
        this.time = time;
    }

    /** Makes the assets match the approved plan: drafts what is missing and drops ads for removed channels. */
    public void generateMissing(Campaign campaign, User user) {
        Map<Channel, CampaignRecommendation> selected = campaign.getRecommendations().stream()
                .filter(CampaignRecommendation::isSelected)
                .collect(Collectors.toMap(CampaignRecommendation::getChannel, r -> r));
        campaign.getAssets().removeIf(a -> a.getChannel() != null && !selected.containsKey(a.getChannel()));

        List<CopyFormat> needed = new ArrayList<>(selected.keySet().stream().sorted().map(CopyFormat::ad).toList());
        needed.add(CopyFormat.landingPage());
        needed.add(CopyFormat.registrationForm());
        needed.removeAll(campaign.getAssets().stream().map(CampaignAsset::format).toList());
        if (needed.isEmpty()) {
            return;
        }

        Brief brief = campaign.getBrief().toBrief();
        // In parallel, because a language model may take seconds per asset.
        List<GeneratedCopy> copies = needed.parallelStream()
                .map(format -> generator.generate(new GenerationRequest(brief, format, 0))).toList();
        for (int i = 0; i < needed.size(); i++) {
            CopyFormat format = needed.get(i);
            CampaignRecommendation channel = selected.get(format.channel());
            campaign.getAssets().add(new CampaignAsset(campaign, format,
                    channel == null ? brief.audience() : channel.getAudience(),
                    channel == null ? "Turn visitors into registrations" : channel.getObjective(),
                    copies.get(i), time.now()));
        }
        repository.flush();
        audit.record(user, campaign, AuditAction.ASSETS_GENERATED, needed.size() + " drafts: "
                + campaign.getAssets().stream().filter(a -> needed.contains(a.format()))
                .map(CampaignAsset::getName).collect(Collectors.joining(", ")));
    }

    @Transactional
    public CampaignView edit(UUID campaignId, UUID assetId, AssetEditRequest request, User user) {
        Campaign campaign = loadInReview(campaignId);
        CampaignAsset asset = find(campaign, assetId);
        requireRevision(asset, request.revision());
        List<String> changed = changedParts(asset, request);
        if (changed.isEmpty()) {
            return views.view(campaign);
        }
        boolean wasApproved = asset.isApproved();
        asset.edit(request.headline().strip(), request.primaryText().strip(), request.description().strip(),
                request.callToAction().strip(), clean(request.benefits()), formFields(request), time.now());
        campaign.touch(time.now());
        audit.record(user, campaign, AuditAction.ASSET_EDITED, asset.getName() + ": changed "
                + String.join(", ", changed) + (wasApproved ? ". Approval withdrawn" : ""));
        return views.view(campaign);
    }

    @Transactional
    public CampaignView regenerate(UUID campaignId, UUID assetId, User user) {
        Campaign campaign = loadInReview(campaignId);
        CampaignAsset asset = find(campaign, assetId);
        boolean wasApproved = asset.isApproved();
        asset.regenerate(generator.generate(new GenerationRequest(campaign.getBrief().toBrief(), asset.format(),
                asset.getVariant() + 1)), time.now());
        campaign.touch(time.now());
        audit.record(user, campaign, AuditAction.ASSET_REGENERATED, asset.getName() + ": new "
                + (asset.getGenerator() == GeneratedCopy.Generator.LLM ? "AI" : "template") + " draft"
                + (wasApproved ? ". Approval withdrawn" : ""));
        return views.view(campaign);
    }

    /** The compliance gate. Checks run here on the stored content, whatever the client reported. */
    @Transactional
    public CampaignView approve(UUID campaignId, UUID assetId, int revision, User user) {
        Campaign campaign = loadInReview(campaignId);
        CampaignAsset asset = find(campaign, assetId);
        requireRevision(asset, revision);
        List<CheckResult> failures = views.check(asset).stream().filter(CheckResult::isFailed).toList();
        if (!failures.isEmpty()) {
            audit.recordRefusal(user, campaign, AuditAction.ASSET_APPROVAL_BLOCKED, asset.getName() + ": "
                    + failures.stream().map(CheckResult::label).collect(Collectors.joining(", ")));
            throw DomainException.blocked("COMPLIANCE_FAILED",
                    asset.getName() + " cannot be approved until its failed checks are fixed.",
                    failures.stream().map(CheckResult::message).toList());
        }
        if (!asset.isApproved()) {
            asset.approve(user, time.now());
            campaign.touch(time.now());
            audit.record(user, campaign, AuditAction.ASSET_APPROVED, asset.getName() + ", revision " + asset.getRevision());
        }
        return views.view(campaign);
    }

    private Campaign loadInReview(UUID id) {
        Campaign campaign = campaigns.load(id);
        campaign.requireStatus(CampaignStatus.IN_REVIEW, campaign.getStatus() == CampaignStatus.LAUNCHED
                ? "A launched campaign cannot be changed." : "Approve the campaign plan before working on assets.");
        return campaign;
    }

    private static CampaignAsset find(Campaign campaign, UUID assetId) {
        return campaign.getAssets().stream().filter(asset -> asset.getId().equals(assetId)).findFirst()
                .orElseThrow(() -> DomainException.notFound("This asset does not exist in the campaign."));
    }

    private static void requireRevision(CampaignAsset asset, int revision) {
        if (asset.getRevision() != revision) {
            throw DomainException.conflict("STALE_REVISION",
                    asset.getName() + " changed since you opened it. Reload to see the latest version.");
        }
    }

    private static List<String> changedParts(CampaignAsset asset, AssetEditRequest request) {
        List<String> changed = new ArrayList<>();
        addIfChanged(changed, "headline", asset.getHeadline(), request.headline().strip());
        addIfChanged(changed, "primary text", asset.getPrimaryText(), request.primaryText().strip());
        addIfChanged(changed, "description", asset.getDescription(), request.description().strip());
        addIfChanged(changed, "call to action", asset.getCallToAction(), request.callToAction().strip());
        if (asset.getType() == CopyFormat.Type.LANDING_PAGE) {
            addIfChanged(changed, "benefits", List.copyOf(asset.getBenefits()), clean(request.benefits()));
        }
        if (asset.getForm() != null && request.formFields() != null) {
            addIfChanged(changed, "form fields", describe(asset.getForm().getFields()), describe(formFields(request)));
        }
        return changed;
    }

    private static void addIfChanged(List<String> changed, String part, Object before, Object after) {
        if (!Objects.equals(before, after)) {
            changed.add(part);
        }
    }

    private static List<String> clean(List<String> benefits) {
        return benefits == null ? List.of()
                : benefits.stream().map(String::strip).filter(benefit -> !benefit.isEmpty()).toList();
    }

    private static List<FormField> formFields(AssetEditRequest request) {
        return request.formFields() == null ? null
                : request.formFields().stream().map(AssetEditRequest.Field::toFormField).toList();
    }

    private static List<List<Object>> describe(List<FormField> fields) {
        return fields.stream().map(f -> List.<Object>of(f.getKey(), f.getLabel(), f.getType(), f.isRequired())).toList();
    }
}
