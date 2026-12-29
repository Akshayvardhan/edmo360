package com.edmo360.campaign;

import com.edmo360.auth.CurrentUser;
import com.edmo360.campaign.dto.AssetApprovalRequest;
import com.edmo360.campaign.dto.AssetEditRequest;
import com.edmo360.campaign.dto.BriefRequest;
import com.edmo360.campaign.dto.CampaignListItem;
import com.edmo360.campaign.dto.CampaignView;
import com.edmo360.campaign.dto.LaunchRequest;
import com.edmo360.campaign.dto.PlanUpdateRequest;
import com.edmo360.planning.Optimization;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Marketing Manager only. SecurityConfig enforces this for the whole path. */
@RestController
@RequestMapping("/api/campaigns")
public class CampaignController {

    private final CampaignService campaigns;
    private final PlanService plans;
    private final AssetService assets;
    private final LaunchService launches;
    private final CurrentUser currentUser;

    public CampaignController(CampaignService campaigns, PlanService plans, AssetService assets,
                              LaunchService launches, CurrentUser currentUser) {
        this.campaigns = campaigns;
        this.plans = plans;
        this.assets = assets;
        this.launches = launches;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<CampaignListItem> list() {
        return campaigns.findAll().stream().map(CampaignListItem::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CampaignView create(@Valid @RequestBody BriefRequest request) {
        return campaigns.create(request.toBrief(), currentUser.get());
    }

    @GetMapping("/{id}")
    public CampaignView get(@PathVariable UUID id) {
        return campaigns.find(id);
    }

    @PutMapping("/{id}/brief")
    public CampaignView updateBrief(@PathVariable UUID id, @Valid @RequestBody BriefRequest request) {
        return campaigns.updateBrief(id, request.toBrief(), currentUser.get());
    }

    @PostMapping("/{id}/recommendations")
    public CampaignView regenerateRecommendations(@PathVariable UUID id) {
        return campaigns.regenerateRecommendations(id, currentUser.get());
    }

    @PutMapping("/{id}/plan")
    public CampaignView updatePlan(@PathVariable UUID id, @Valid @RequestBody PlanUpdateRequest request) {
        return plans.update(id, request.channels(), currentUser.get());
    }

    @GetMapping("/{id}/plan/optimization")
    public Optimization previewOptimization(@PathVariable UUID id) {
        return plans.previewOptimization(id);
    }

    @PostMapping("/{id}/plan/optimization")
    public CampaignView applyOptimization(@PathVariable UUID id) {
        return plans.applyOptimization(id, currentUser.get());
    }

    @PostMapping("/{id}/plan/approval")
    public CampaignView approvePlan(@PathVariable UUID id) {
        return plans.approve(id, currentUser.get());
    }

    @PostMapping("/{id}/plan/reopening")
    public CampaignView reopenPlan(@PathVariable UUID id) {
        return plans.reopen(id, currentUser.get());
    }

    @PutMapping("/{id}/assets/{assetId}")
    public CampaignView editAsset(@PathVariable UUID id, @PathVariable UUID assetId,
                                  @Valid @RequestBody AssetEditRequest request) {
        return assets.edit(id, assetId, request, currentUser.get());
    }

    @PostMapping("/{id}/assets/{assetId}/regeneration")
    public CampaignView regenerateAsset(@PathVariable UUID id, @PathVariable UUID assetId) {
        return assets.regenerate(id, assetId, currentUser.get());
    }

    @PostMapping("/{id}/assets/{assetId}/approval")
    public CampaignView approveAsset(@PathVariable UUID id, @PathVariable UUID assetId,
                                     @Valid @RequestBody AssetApprovalRequest request) {
        return assets.approve(id, assetId, request.revision(), currentUser.get());
    }

    @PostMapping("/{id}/launch")
    public CampaignView launch(@PathVariable UUID id, @Valid @RequestBody LaunchRequest request) {
        return launches.launch(id, currentUser.get());
    }
}
