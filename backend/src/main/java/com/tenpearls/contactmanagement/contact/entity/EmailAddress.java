package com.tenpearls.contactmanagement.contact.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One labeled email address of a contact. Managed through {@link Contact#addEmail}.
 */
@Entity
@Table(name = "contact_emails")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmailAddress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contact_id", nullable = false)
    @Setter(AccessLevel.PACKAGE) // only Contact links/unlinks emails
    private Contact contact;

    @Setter
    @Column(name = "email", nullable = false, length = 254)
    private String email;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "label", nullable = false, length = 20)
    private ContactLabel label;

    public EmailAddress(String email, ContactLabel label) {
        this.email = email;
        this.label = label;
    }
}
