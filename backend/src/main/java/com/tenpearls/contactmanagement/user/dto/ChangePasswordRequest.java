package com.tenpearls.contactmanagement.user.dto;

import com.tenpearls.contactmanagement.security.ValidPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank @Size(max = 72) String currentPassword,
        @ValidPassword String newPassword) {
}
