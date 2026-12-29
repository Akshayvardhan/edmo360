package com.edmo360.compliance;

import java.util.List;

/**
 * What the checker sees of an asset.
 *
 * @param format     a channel name, LANDING_PAGE or REGISTRATION_FORM
 * @param formFields null unless the asset is a registration form
 */
public record AssetContent(
        String format,
        String headline,
        String primaryText,
        String description,
        String callToAction,
        List<String> benefits,
        List<FormFieldContent> formFields) {

    public record FormFieldContent(String key, String label, String type, boolean required) {
    }

    public boolean isForm() {
        return formFields != null;
    }
}
