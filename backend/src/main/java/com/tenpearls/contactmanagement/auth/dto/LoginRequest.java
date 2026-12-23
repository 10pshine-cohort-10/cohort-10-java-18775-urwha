package com.tenpearls.contactmanagement.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Locale;

/** Login form: the email or phone used at registration, plus the password. */
public record LoginRequest(
        @NotBlank @Size(max = 254) String emailOrPhone,
        @NotBlank @Size(max = 72) String password) {

    public LoginRequest {
        if (emailOrPhone != null) {
            emailOrPhone = emailOrPhone.strip();
            if (emailOrPhone.contains("@")) {
                emailOrPhone = emailOrPhone.toLowerCase(Locale.ROOT);
            }
        }
    }
}
