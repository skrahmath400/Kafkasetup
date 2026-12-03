package com.kafkaworking.project.entity;

/** What a role may do. Fixed in code because each one protects particular APIs. */
public enum Permission {
    MANAGE_PRODUCTS("Add products, restock and run sales"),
    VIEW_ALL_ORDERS("See every customer's orders"),
    MANAGE_USERS("See users and give them roles"),
    MANAGE_ROLES("Create, change and delete roles"),
    VIEW_SYSTEM("Use the Kafka test and monitoring APIs");

    private final String description;

    Permission(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }
}
