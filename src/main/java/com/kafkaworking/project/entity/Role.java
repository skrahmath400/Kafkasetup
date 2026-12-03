package com.kafkaworking.project.entity;

import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** The role master: roles are data, created by an admin while the application runs. */
@Entity
@Table(schema = "testing", name = "test_role")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Role {
    /** Always has every permission. */
    public static final String ADMIN = "ADMIN";
    /** What everyone gets on registration: no extra permissions. */
    public static final String CUSTOMER = "CUSTOMER";

    @Id
    private String name;
    private String description;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(schema = "testing", name = "test_role_permission", joinColumns = @JoinColumn(name = "role_name"))
    @Column(name = "permission")
    @Enumerated(EnumType.STRING)
    private Set<Permission> permissions = new HashSet<>();

    /** The two roles the application depends on cannot be changed or deleted. */
    public boolean isSystem() {
        return ADMIN.equals(name) || CUSTOMER.equals(name);
    }
}
