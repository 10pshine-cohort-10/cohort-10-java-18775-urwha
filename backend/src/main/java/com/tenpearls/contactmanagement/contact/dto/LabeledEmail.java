package com.tenpearls.contactmanagement.contact.dto;

import com.tenpearls.contactmanagement.contact.entity.ContactLabel;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** One email address of a contact with its label, e.g. {@code {"email":"a@b.com","label":"WORK"}}. */
public record LabeledEmail(@NotBlank @Email @Size(max = 254) String email, @NotNull ContactLabel label) {

    public LabeledEmail {
        email = email == null ? null : email.strip();
    }
}
