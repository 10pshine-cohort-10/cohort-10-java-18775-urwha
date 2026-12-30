package com.tenpearls.contactmanagement.contact.dto;

import com.tenpearls.contactmanagement.contact.entity.Contact;

import java.util.List;

public record ContactResponse(Long id, String firstName, String lastName, String address, String notes,
                              List<LabeledEmail> emails, List<LabeledPhone> phones) {

    public static ContactResponse from(Contact contact) {
        return new ContactResponse(contact.getId(), contact.getFirstName(), contact.getLastName(),
                contact.getAddress(), contact.getNotes(),
                contact.getEmails().stream().map(e -> new LabeledEmail(e.getEmail(), e.getLabel())).toList(),
                contact.getPhones().stream().map(p -> new LabeledPhone(p.getNumber(), p.getLabel())).toList());
    }
}
