package com.tenpearls.contactmanagement.contact.repository;

import com.tenpearls.contactmanagement.contact.entity.Contact;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

/**
 * Emails and phones are saved through their Contact (cascade), so they have no repository.
 * Soft-deleted contacts are excluded from every query by Contact's @SQLRestriction.
 */
public interface ContactRepository extends JpaRepository<Contact, Long>, JpaSpecificationExecutor<Contact> {

    /** Finds a contact only if it belongs to the given user. */
    Optional<Contact> findByIdAndOwnerId(Long id, Long ownerId);

    /** Same, but locks the row until the transaction ends (used by update and delete). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Contact> findLockedByIdAndOwnerId(Long id, Long ownerId);
}
