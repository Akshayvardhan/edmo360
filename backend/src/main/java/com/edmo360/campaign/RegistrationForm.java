package com.edmo360.campaign;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The fields behind a registration form asset. */
@Entity
@Table(name = "registration_forms")
public class RegistrationForm {

    private static final List<FormField> DEFAULT_FIELDS = List.of(
            new FormField("fullName", "Full name", FieldType.TEXT, true),
            new FormField("email", "Email address", FieldType.EMAIL, true),
            new FormField("phone", "Phone number", FieldType.PHONE, false),
            new FormField("academicInterest", "Academic interest", FieldType.TEXT, true),
            new FormField("emailConsent",
                    "I agree to receive emails about this event and related programs. I can unsubscribe at any time.",
                    FieldType.CHECKBOX, true));

    @Id
    private UUID assetId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id")
    private CampaignAsset asset;

    @ElementCollection
    @CollectionTable(name = "registration_form_fields", joinColumns = @JoinColumn(name = "form_id"))
    @OrderColumn(name = "position")
    private List<FormField> fields = new ArrayList<>();

    protected RegistrationForm() {
    }

    RegistrationForm(CampaignAsset asset) {
        this.asset = asset;
        this.fields.addAll(DEFAULT_FIELDS);
    }

    void replaceFields(List<FormField> newFields) {
        fields.clear();
        fields.addAll(newFields);
    }

    public List<FormField> getFields() {
        return fields;
    }
}
