package com.tenpearls.contactmanagement.auth.dto;

import com.tenpearls.contactmanagement.user.dto.UserResponse;

import java.time.Instant;

/** Returned by register and login: a bearer token, when it expires, and the user it belongs to. */
public record AuthResponse(String accessToken, Instant expiresAt, UserResponse user) {
}
