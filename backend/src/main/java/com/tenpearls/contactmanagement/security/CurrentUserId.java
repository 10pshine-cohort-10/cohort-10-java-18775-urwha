package com.tenpearls.contactmanagement.security;

import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Injects the logged-in user's id into a controller parameter of type {@code Long}.
 * Tokens carry the user id as their subject (see {@link JwtService}).
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@AuthenticationPrincipal(expression = "T(Long).valueOf(subject)")
@Parameter(hidden = true)
public @interface CurrentUserId {
}
