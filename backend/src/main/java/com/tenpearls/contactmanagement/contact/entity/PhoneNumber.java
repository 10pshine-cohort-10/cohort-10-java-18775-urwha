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
 * One labeled phone number of a contact. Managed through {@link Contact#addPhone}.
 */
@Entity
@Table(name = "contact_phones")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PhoneNumber {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contact_id", nullable = false)
    @Setter(AccessLevel.PACKAGE) // only Contact links/unlinks phones
    private Contact contact;

    @Setter
    @Column(name = "phone_number", nullable = false, length = 20)
    private String number;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "label", nullable = false, length = 20)
    private ContactLabel label;

    public PhoneNumber(String number, ContactLabel label) {
        this.number = number;
        this.label = label;
    }
}
