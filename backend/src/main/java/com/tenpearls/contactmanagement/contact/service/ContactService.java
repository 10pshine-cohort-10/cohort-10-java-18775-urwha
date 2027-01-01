package com.tenpearls.contactmanagement.contact.service;

import com.tenpearls.contactmanagement.common.exception.BadRequestException;
import com.tenpearls.contactmanagement.common.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.common.response.PageResponse;
import com.tenpearls.contactmanagement.contact.dto.ContactRequest;
import com.tenpearls.contactmanagement.contact.dto.ContactResponse;
import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.contact.entity.EmailAddress;
import com.tenpearls.contactmanagement.contact.entity.PhoneNumber;
import com.tenpearls.contactmanagement.contact.repository.ContactRepository;
import com.tenpearls.contactmanagement.contact.repository.ContactSpecifications;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Contacts are always looked up together with their owner, so a user can never read or change
 * someone else's contact: it simply doesn't exist for them (404, not 403).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContactService {

    /** Fields the list can be sorted by; anything else (e.g. owner.passwordHash) is rejected. */
    private static final Set<String> SORTABLE = Set.of("firstName", "lastName", "createdAt", "updatedAt");

    private final ContactRepository contactRepository;
    private final UserRepository userRepository;

    /** Lists the owner's contacts, optionally filtered by a search term (see ContactSpecifications). */
    @Transactional(readOnly = true)
    public PageResponse<ContactResponse> list(Long ownerId, String search, Pageable pageable) {
        Set<String> seen = new HashSet<>();
        for (Sort.Order order : pageable.getSort()) {
            if (!SORTABLE.contains(order.getProperty())) {
                throw new BadRequestException("Cannot sort by '" + order.getProperty()
                        + "'; use firstName, lastName, createdAt or updatedAt");
            }
            if (!seen.add(order.getProperty())) { // SQL Server rejects a column twice in ORDER BY
                throw new BadRequestException("Cannot sort by '" + order.getProperty() + "' more than once");
            }
        }
        if (pageable.getOffset() > Integer.MAX_VALUE) { // JPA offsets are ints
            throw new BadRequestException("Page number is too large");
        }
        Specification<Contact> filter = ContactSpecifications.ownedBy(ownerId);
        if (StringUtils.hasText(search)) {
            filter = filter.and(ContactSpecifications.matches(search.strip()));
        }
        // id last, so contacts with equal names keep the same order from page to page
        Pageable stable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                pageable.getSort().and(Sort.by("id")));
        return PageResponse.from(contactRepository.findAll(filter, stable).map(ContactResponse::from));
    }

    @Transactional
    public ContactResponse create(Long ownerId, ContactRequest request) {
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("User", ownerId));
        Contact contact = new Contact(owner, request.firstName(), request.lastName());
        copyDetails(request, contact);
        Contact saved = contactRepository.save(contact);
        log.info("Contact created, id={}, ownerId={}", saved.getId(), ownerId);
        return ContactResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public ContactResponse get(Long ownerId, Long id) {
        return ContactResponse.from(findOwned(ownerId, id));
    }

    @Transactional
    public ContactResponse update(Long ownerId, Long id, ContactRequest request) {
        Contact contact = findOwnedForWrite(ownerId, id);
        contact.setFirstName(request.firstName());
        contact.setLastName(request.lastName());
        copyDetails(request, contact);
        log.info("Contact updated, id={}", id);
        return ContactResponse.from(contact);
    }

    /** Soft delete: the row stays, but the contact disappears from every query. */
    @Transactional
    public void delete(Long ownerId, Long id) {
        findOwnedForWrite(ownerId, id).markDeleted();
        log.info("Contact deleted, id={}", id);
    }

    private Contact findOwned(Long ownerId, Long id) {
        return contactRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Contact", id));
    }

    /**
     * Locked until the transaction ends, so a concurrent update and delete run one after another:
     * the waiting one re-reads the row, and a contact deleted meanwhile is a 404 instead of coming back.
     */
    private Contact findOwnedForWrite(Long ownerId, Long id) {
        return contactRepository.findLockedByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Contact", id));
    }

    /** Everything except the name; emails and phones are replaced as a whole. */
    private static void copyDetails(ContactRequest request, Contact contact) {
        contact.setAddress(request.address());
        contact.setNotes(request.notes());
        List.copyOf(contact.getEmails()).forEach(contact::removeEmail);
        List.copyOf(contact.getPhones()).forEach(contact::removePhone);
        request.emails().forEach(e -> contact.addEmail(new EmailAddress(e.email(), e.label())));
        request.phones().forEach(p -> contact.addPhone(new PhoneNumber(p.number(), p.label())));
    }
}
