package com.tenpearls.contactmanagement.contact.dto;

import com.tenpearls.contactmanagement.contact.entity.ContactLabel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** One phone number of a contact with its label, e.g. {@code {"number":"+923001234567","label":"HOME"}}. */
public record LabeledPhone(
        @NotBlank
        @Pattern(regexp = "\\+?\\d{7,15}", message = "must be 7 to 15 digits, optionally starting with +")
        String number,
        @NotNull ContactLabel label) {

    public LabeledPhone {
        number = number == null ? null : number.strip();
    }
}
