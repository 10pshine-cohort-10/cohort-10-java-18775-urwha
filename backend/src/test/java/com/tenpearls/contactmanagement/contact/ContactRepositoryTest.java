package com.tenpearls.contactmanagement.contact;

import com.tenpearls.contactmanagement.config.JpaAuditingConfig;
import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.contact.entity.ContactLabel;
import com.tenpearls.contactmanagement.contact.entity.EmailAddress;
import com.tenpearls.contactmanagement.contact.entity.PhoneNumber;
import com.tenpearls.contactmanagement.contact.repository.ContactRepository;
import com.tenpearls.contactmanagement.contact.repository.ContactSpecifications;
import com.tenpearls.contactmanagement.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
@ActiveProfiles("test")
class ContactRepositoryTest {

    @Autowired
    private ContactRepository contactRepository;

    @Autowired
    private TestEntityManager em;

    private User owner;
    private User otherUser;

    @BeforeEach
    void setUp() {
        owner = em.persist(new User("Owner", "One", "owner@example.com", null, "hash"));
        otherUser = em.persist(new User("Other", "Two", "other@example.com", null, "hash"));
    }

    @Test
    void savesContactWithEmailsAndPhonesTogether() {
        Contact contact = new Contact(owner, "Ahmed", "Khan");
        contact.setAddress("Karachi");
        contact.addEmail(new EmailAddress("ahmed@work.com", ContactLabel.WORK));
        contact.addEmail(new EmailAddress("ahmed@home.com", ContactLabel.HOME));
        contact.addPhone(new PhoneNumber("+923001234567", ContactLabel.PERSONAL));
        Long id = contactRepository.saveAndFlush(contact).getId();
        em.clear(); // force a real reload from the database

        Contact loaded = contactRepository.findById(id).orElseThrow();

        assertThat(loaded.getEmails()).extracting(EmailAddress::getEmail)
                .containsExactlyInAnyOrder("ahmed@work.com", "ahmed@home.com");
        assertThat(loaded.getPhones()).extracting(PhoneNumber::getLabel)
                .containsExactly(ContactLabel.PERSONAL);
        assertThat(loaded.getAddress()).isEqualTo("Karachi");
        assertThat(loaded.getCreatedAt()).isNotNull();
    }

    @Test
    void findsContactOnlyForItsOwner() {
        Long id = contactRepository.saveAndFlush(new Contact(owner, "Zara", null)).getId();

        assertThat(contactRepository.findByIdAndOwnerId(id, owner.getId())).isPresent();
        assertThat(contactRepository.findByIdAndOwnerId(id, otherUser.getId())).isEmpty();
        assertThat(contactRepository.findLockedByIdAndOwnerId(id, owner.getId())).isPresent();
        assertThat(contactRepository.findLockedByIdAndOwnerId(id, otherUser.getId())).isEmpty();
    }

    @Test
    void softDeletedContactIsHiddenButRowRemains() {
        Contact contact = contactRepository.saveAndFlush(new Contact(owner, "Bilal", "Ahmed"));
        Long id = contact.getId();

        contact.markDeleted();
        contactRepository.saveAndFlush(contact);
        em.clear();

        assertThat(contact.isDeleted()).isTrue();
        assertThat(contactRepository.findById(id)).isEmpty();
        assertThat(contactRepository.findByIdAndOwnerId(id, owner.getId())).isEmpty();
        assertThat(contactRepository.findLockedByIdAndOwnerId(id, owner.getId())).isEmpty();
        Number rowsInTable = (Number) em.getEntityManager()
                .createNativeQuery("SELECT COUNT(*) FROM contacts WHERE id = :id")
                .setParameter("id", id)
                .getSingleResult();
        assertThat(rowsInTable.intValue()).isEqualTo(1);
    }

    @Test
    void removingAnEmailDeletesItsRow() {
        Contact contact = new Contact(owner, "Hina", "Raza");
        EmailAddress keep = new EmailAddress("keep@example.com", ContactLabel.WORK);
        EmailAddress drop = new EmailAddress("drop@example.com", ContactLabel.OTHER);
        contact.addEmail(keep);
        contact.addEmail(drop);
        contactRepository.saveAndFlush(contact);

        contact.removeEmail(drop);
        contactRepository.saveAndFlush(contact);
        em.clear();

        Contact loaded = contactRepository.findById(contact.getId()).orElseThrow();
        assertThat(loaded.getEmails()).extracting(EmailAddress::getEmail)
                .containsExactly("keep@example.com");
    }

    @Test
    void searchMatchesNameEmailOrPhoneOfOwnLiveContactsOnly() {
        Contact ahmed = new Contact(owner, "Ahmed", "Khan");
        ahmed.addEmail(new EmailAddress("ahmed@work.com", ContactLabel.WORK));
        ahmed.addEmail(new EmailAddress("ahmed@home.com", ContactLabel.HOME));
        Contact sara = new Contact(owner, "Sara", null);
        sara.addPhone(new PhoneNumber("+923001234567", ContactLabel.HOME));
        Contact deleted = new Contact(owner, "Ahmed", "Deleted");
        deleted.markDeleted();
        contactRepository.saveAllAndFlush(List.of(ahmed, sara, deleted, new Contact(otherUser, "Ahmed", "Other")));

        assertThat(search("AHMED")).containsExactly("Khan");
        assertThat(search("khan")).containsExactly("Khan");
        assertThat(search(".com")).containsExactly("Khan"); // two emails match, the contact is listed once
        assertThat(search("3001234")).containsExactly((String) null);
        assertThat(search("%")).isEmpty();
    }

    /** Last names of the owner's contacts matching the term. */
    private List<String> search(String term) {
        return contactRepository.findAll(ContactSpecifications.ownedBy(owner.getId())
                        .and(ContactSpecifications.matches(term)), Sort.by("id"))
                .stream().map(Contact::getLastName).toList();
    }
}
