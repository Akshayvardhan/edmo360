package com.edmo360.auth;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Rows are created by the V1 migration. */
@Entity
@Table(name = "roles")
public class Role {

    @Id
    private Short id;

    @Enumerated(EnumType.STRING)
    private RoleName name;

    private String description;

    protected Role() {
    }

    public RoleName getName() {
        return name;
    }
}
