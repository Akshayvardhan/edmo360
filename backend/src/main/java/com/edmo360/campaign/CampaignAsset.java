package com.edmo360.campaign;

import com.edmo360.auth.User;
import com.edmo360.compliance.AssetContent;
import com.edmo360.generation.CopyFormat;
import com.edmo360.generation.GeneratedCopy;
import com.edmo360.planning.Channel;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One thing to review: a channel ad, the landing page or the registration form. */
@Entity
@Table(name = "campaign_assets")
public class CampaignAsset {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Campaign campaign;

    @Enumerated(EnumType.STRING)
    private CopyFormat.Type type;

    @Enumerated(EnumType.STRING)
    private Channel channel;

    private String headline;
    private String primaryText;
    private String description;
    private String callToAction;
    private String audience;
    private String objective;

    @Enumerated(EnumType.STRING)
    private AssetStatus status = AssetStatus.PENDING;

    @Enumerated(EnumType.STRING)
    private GeneratedCopy.Generator generator;

    private int variant;
    private int revision;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by")
    private User approvedBy;

    private Instant approvedAt;
    private Instant updatedAt;

    @ElementCollection
    @CollectionTable(name = "landing_page_benefits", joinColumns = @JoinColumn(name = "asset_id"))
    @OrderColumn(name = "position")
    @Column(name = "benefit")
    private List<String> benefits = new ArrayList<>();

    @OneToOne(mappedBy = "asset", cascade = CascadeType.ALL, orphanRemoval = true)
    private RegistrationForm form;

    protected CampaignAsset() {
    }

    CampaignAsset(Campaign campaign, CopyFormat format, String audience, String objective,
                  GeneratedCopy copy, Instant now) {
        this.campaign = campaign;
        this.type = format.type();
        this.channel = format.channel();
        this.audience = audience;
        this.objective = objective;
        if (type == CopyFormat.Type.REGISTRATION_FORM) {
            this.form = new RegistrationForm(this);
        }
        write(copy.headline(), copy.primaryText(), copy.description(), copy.callToAction(), copy.benefits(), now);
        this.generator = copy.generator();
        this.variant = 0;
    }

    /** Any change to the content withdraws an earlier approval, because that approval was for different words. */
    void edit(String headline, String primaryText, String description, String callToAction,
              List<String> benefits, List<FormField> fields, Instant now) {
        write(headline, primaryText, description, callToAction, benefits, now);
        if (form != null && fields != null) {
            form.replaceFields(fields);
        }
    }

    void regenerate(GeneratedCopy copy, Instant now) {
        write(copy.headline(), copy.primaryText(), copy.description(), copy.callToAction(), copy.benefits(), now);
        generator = copy.generator();
        variant++;
    }

    void approve(User user, Instant now) {
        status = AssetStatus.APPROVED;
        approvedBy = user;
        approvedAt = now;
    }

    private void write(String headline, String primaryText, String description, String callToAction,
                       List<String> benefits, Instant now) {
        this.headline = headline;
        this.primaryText = primaryText;
        this.description = description;
        this.callToAction = callToAction;
        this.benefits.clear();
        if (type == CopyFormat.Type.LANDING_PAGE && benefits != null) {
            this.benefits.addAll(benefits);
        }
        status = AssetStatus.PENDING;
        approvedBy = null;
        approvedAt = null;
        updatedAt = now;
        revision++;
    }

    AssetContent toContent() {
        List<AssetContent.FormFieldContent> fields = form == null ? null : form.getFields().stream()
                .map(f -> new AssetContent.FormFieldContent(f.getKey(), f.getLabel(), f.getType().name(), f.isRequired()))
                .toList();
        return new AssetContent(format().key(), headline, primaryText, description, callToAction, benefits, fields);
    }

    CopyFormat format() {
        return new CopyFormat(type, channel);
    }

    /** How people refer to this asset, for example "Google Search ad". */
    public String getName() {
        return switch (type) {
            case AD -> switch (channel) {
                case EMAIL -> "Email";
                case ORGANIC_SOCIAL -> "Organic social post";
                case META_ADS -> "Meta ad";
                case LINKEDIN_ADS -> "LinkedIn ad";
                default -> channel.label() + " ad";
            };
            case LANDING_PAGE -> "Landing page";
            case REGISTRATION_FORM -> "Registration form";
        };
    }

    public boolean isApproved() {
        return status == AssetStatus.APPROVED;
    }

    public UUID getId() {
        return id;
    }

    public CopyFormat.Type getType() {
        return type;
    }

    public Channel getChannel() {
        return channel;
    }

    public String getHeadline() {
        return headline;
    }

    public String getPrimaryText() {
        return primaryText;
    }

    public String getDescription() {
        return description;
    }

    public String getCallToAction() {
        return callToAction;
    }

    public String getAudience() {
        return audience;
    }

    public String getObjective() {
        return objective;
    }

    public GeneratedCopy.Generator getGenerator() {
        return generator;
    }

    public int getVariant() {
        return variant;
    }

    public int getRevision() {
        return revision;
    }

    public User getApprovedBy() {
        return approvedBy;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<String> getBenefits() {
        return benefits;
    }

    public RegistrationForm getForm() {
        return form;
    }
}
