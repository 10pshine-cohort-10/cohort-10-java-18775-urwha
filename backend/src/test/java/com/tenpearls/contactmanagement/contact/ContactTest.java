package com.tenpearls.contactmanagement.contact;

import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.contact.entity.ContactLabel;
import com.tenpearls.contactmanagement.contact.entity.EmailAddress;
import com.tenpearls.contactmanagement.contact.entity.PhoneNumber;
import com.tenpearls.contactmanagement.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Plain unit tests (no Spring, no database) for keeping both sides of the associations in sync. */
class ContactTest {

    private Contact contact;
    private Contact otherContact;

    @BeforeEach
    void setUp() {
        User owner = new User("Owner", "One", "owner@example.com", null, "hash");
        contact = new Contact(owner, "Ahmed", "Khan");
        otherContact = new Contact(owner, "Sara", "Ali");
    }

    @Test
    void addEmailLinksBothSides() {
        EmailAddress email = new EmailAddress("a@example.com", ContactLabel.WORK);

        contact.addEmail(email);

        assertThat(contact.getEmails()).containsExactly(email);
        assertThat(email.getContact()).isSameAs(contact);
    }

    @Test
    void addingSameEmailTwiceDoesNotDuplicateIt() {
        EmailAddress email = new EmailAddress("a@example.com", ContactLabel.WORK);

        contact.addEmail(email);
        contact.addEmail(email);

        assertThat(contact.getEmails()).hasSize(1);
    }

    @Test
    void addEmailRejectsEmailOfAnotherContactAndChangesNothing() {
        EmailAddress email = new EmailAddress("a@example.com", ContactLabel.WORK);
        otherContact.addEmail(email);

        assertThatThrownBy(() -> contact.addEmail(email))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(contact.getEmails()).isEmpty();
        assertThat(otherContact.getEmails()).containsExactly(email);
        assertThat(email.getContact()).isSameAs(otherContact);
    }

    @Test
    void removeEmailUnlinksBothSides() {
        EmailAddress email = new EmailAddress("a@example.com", ContactLabel.WORK);
        contact.addEmail(email);

        contact.removeEmail(email);

        assertThat(contact.getEmails()).isEmpty();
        assertThat(email.getContact()).isNull();
    }

    @Test
    void removeEmailOfAnotherContactLeavesItUnchanged() {
        EmailAddress email = new EmailAddress("a@example.com", ContactLabel.WORK);
        otherContact.addEmail(email);

        contact.removeEmail(email);

        assertThat(otherContact.getEmails()).containsExactly(email);
        assertThat(email.getContact()).isSameAs(otherContact);
    }

    @Test
    void addPhoneRejectsPhoneOfAnotherContactAndChangesNothing() {
        PhoneNumber phone = new PhoneNumber("+923001234567", ContactLabel.HOME);
        otherContact.addPhone(phone);

        assertThatThrownBy(() -> contact.addPhone(phone))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(contact.getPhones()).isEmpty();
        assertThat(phone.getContact()).isSameAs(otherContact);
    }

    @Test
    void addingSamePhoneTwiceDoesNotDuplicateIt() {
        PhoneNumber phone = new PhoneNumber("+923001234567", ContactLabel.HOME);

        contact.addPhone(phone);
        contact.addPhone(phone);

        assertThat(contact.getPhones()).containsExactly(phone);
    }

    @Test
    void removePhoneOnlyUnlinksItsOwnPhone() {
        PhoneNumber own = new PhoneNumber("+923001111111", ContactLabel.HOME);
        PhoneNumber foreign = new PhoneNumber("+923002222222", ContactLabel.WORK);
        contact.addPhone(own);
        otherContact.addPhone(foreign);

        contact.removePhone(foreign);
        contact.removePhone(own);

        assertThat(contact.getPhones()).isEmpty();
        assertThat(own.getContact()).isNull();
        assertThat(foreign.getContact()).isSameAs(otherContact);
    }
}
