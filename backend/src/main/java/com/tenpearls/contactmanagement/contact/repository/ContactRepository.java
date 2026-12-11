package com.tenpearls.contactmanagement.contact.repository;

import com.tenpearls.contactmanagement.contact.entity.Contact;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Emails and phone numbers are saved through their Contact (cascade), so they have no repository.
 * Soft-deleted contacts are excluded from every query by Contact's @SQLRestriction.
 */
public interface ContactRepository extends JpaRepository<Contact, Long> {

    /** Finds a contact only if it belongs to the given user. */
    Optional<Contact> findByIdAndOwnerId(Long id, Long ownerId);
}
