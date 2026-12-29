package com.tenpearls.contactmanagement.contact.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * Body for creating or updating a contact. An update replaces the whole contact, including its
 * emails and phones. Values are normalized on construction, so validation checks what will be stored.
 */
public record ContactRequest(
        @NotBlank @Size(max = 50) String firstName,
        @Size(max = 50) String lastName,
        @Size(max = 255) String address,
        @Size(max = 1000) String notes,
        @Size(max = 10) List<@NotNull @Valid LabeledEmail> emails,
        @Size(max = 10) List<@NotNull @Valid LabeledPhone> phones) {

    public ContactRequest {
        firstName = firstName == null ? null : firstName.strip();
        lastName = trimToNull(lastName);
        address = trimToNull(address);
        notes = trimToNull(notes);
        emails = emails == null ? List.of() : emails;
        phones = phones == null ? List.of() : phones;
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.strip() : null;
    }
}
