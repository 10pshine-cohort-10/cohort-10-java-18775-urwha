package com.tenpearls.contactmanagement.contact.entity;

import com.tenpearls.contactmanagement.common.audit.Auditable;
import com.tenpearls.contactmanagement.user.entity.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A contact owned by one user, with any number of labeled emails and phone numbers.
 *
 * <p>Deletion is soft: {@link #markDeleted()} sets {@code deleted_at}, and the
 * {@link SQLRestriction} hides such rows from every query.
 */
@Entity
@Table(name = "contacts")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Contact extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User owner;

    @Setter
    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @Setter
    @Column(name = "last_name", length = 50)
    private String lastName;

    @Setter
    @Column(name = "address", length = 255)
    private String address;

    @Setter
    @Column(name = "notes", length = 1000)
    private String notes;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @OneToMany(mappedBy = "contact", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<EmailAddress> emails = new ArrayList<>();

    @OneToMany(mappedBy = "contact", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<PhoneNumber> phones = new ArrayList<>();

    public Contact(User owner, String firstName, String lastName) {
        this.owner = owner;
        this.firstName = firstName;
        this.lastName = lastName;
    }

    /** Read-only view; use addEmail/removeEmail to change it. */
    public List<EmailAddress> getEmails() {
        return Collections.unmodifiableList(emails);
    }

    /** Read-only view; use addPhone/removePhone to change it. */
    public List<PhoneNumber> getPhones() {
        return Collections.unmodifiableList(phones);
    }

    /**
     * Attaches an email to this contact. Adding one that is already attached here does nothing.
     *
     * @throws IllegalArgumentException if the email belongs to a different contact
     */
    public void addEmail(EmailAddress email) {
        Objects.requireNonNull(email, "email must not be null");
        if (isSameContact(email.getContact())) {
            return;
        }
        if (email.getContact() != null) {
            throw new IllegalArgumentException("Email address already belongs to another contact");
        }
        emails.add(email);
        email.setContact(this);
    }

    /** Detaches an email. An email that isn't attached to this contact is left unchanged. */
    public void removeEmail(EmailAddress email) {
        if (email != null && emails.remove(email)) {
            email.setContact(null);
        }
    }

    /**
     * Attaches a phone number to this contact. Adding one that is already attached here does nothing.
     *
     * @throws IllegalArgumentException if the phone number belongs to a different contact
     */
    public void addPhone(PhoneNumber phone) {
        Objects.requireNonNull(phone, "phone must not be null");
        if (isSameContact(phone.getContact())) {
            return;
        }
        if (phone.getContact() != null) {
            throw new IllegalArgumentException("Phone number already belongs to another contact");
        }
        phones.add(phone);
        phone.setContact(this);
    }

    /** Detaches a phone number. One that isn't attached to this contact is left unchanged. */
    public void removePhone(PhoneNumber phone) {
        if (phone != null && phones.remove(phone)) {
            phone.setContact(null);
        }
    }

    /** True if {@code other} is this contact, including a Hibernate proxy of it. */
    private boolean isSameContact(Contact other) {
        return other != null && (other == this || (id != null && id.equals(other.getId())));
    }

    public void markDeleted() {
        this.deletedAt = Instant.now();
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }
}
