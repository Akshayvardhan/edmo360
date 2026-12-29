package com.edmo360.campaign.dto;

import com.edmo360.campaign.FieldType;
import com.edmo360.campaign.FormField;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Drafts may break compliance rules while someone works on them, so only storage limits apply here.
 * The compliance checks run at approval and again at launch.
 *
 * @param revision the revision the editor started from; an older one is refused
 */
public record AssetEditRequest(
        @NotNull Integer revision,
        @NotNull @Size(max = 300, message = "Use at most 300 characters") String headline,
        @NotNull @Size(max = 3000, message = "Use at most 3,000 characters") String primaryText,
        @NotNull @Size(max = 600, message = "Use at most 600 characters") String description,
        @NotNull @Size(max = 100, message = "Use at most 100 characters") String callToAction,
        @Size(max = 8, message = "Use at most 8 benefits")
        List<@NotNull @Size(max = 200, message = "Use at most 200 characters") String> benefits,
        @Size(max = 15, message = "Use at most 15 fields") List<@Valid @NotNull Field> formFields) {

    public record Field(
            @NotNull @Pattern(regexp = "[a-zA-Z][a-zA-Z0-9]{0,39}", message = "Invalid field key") String key,
            @NotNull @Size(max = 300, message = "Use at most 300 characters") String label,
            @NotNull FieldType type,
            boolean required) {

        public FormField toFormField() {
            return new FormField(key, label.strip(), type, required);
        }
    }
}
