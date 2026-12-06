package com.tenpearls.contactmanagement.contact.entity;

/**
 * Label for a contact's email address or phone number.
 * Stored by name; must match the CHECK constraints in the V1 migration.
 */
public enum ContactLabel {
    WORK,
    HOME,
    PERSONAL,
    OTHER
}
