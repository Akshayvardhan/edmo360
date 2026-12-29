package com.edmo360.campaign;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Embeddable
public class FormField {

    @Column(name = "field_key")
    private String key;

    private String label;

    @Enumerated(EnumType.STRING)
    @Column(name = "field_type")
    private FieldType type;

    private boolean required;

    protected FormField() {
    }

    public FormField(String key, String label, FieldType type, boolean required) {
        this.key = key;
        this.label = label;
        this.type = type;
        this.required = required;
    }

    public String getKey() {
        return key;
    }

    public String getLabel() {
        return label;
    }

    public FieldType getType() {
        return type;
    }

    public boolean isRequired() {
        return required;
    }
}
