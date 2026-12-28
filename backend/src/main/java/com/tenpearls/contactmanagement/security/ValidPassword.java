package com.tenpearls.contactmanagement.security;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * Password rules for new passwords (register, change password): at least 8 characters, at least one
 * letter and one digit, and at most 72 bytes, the most BCrypt can hash. Emoji and non-English
 * letters take 2-4 bytes each. Null is invalid.
 */
@Documented
@Constraint(validatedBy = ValidPassword.Validator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPassword {

    String message() default "must be 8 to 72 characters (emoji and non-English letters count as more) "
            + "and contain at least one letter and one digit";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<ValidPassword, String> {

        private static final Pattern LETTER_AND_DIGIT = Pattern.compile("(?=.*[A-Za-z])(?=.*\\d).*");

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            return value != null
                    && value.length() >= 8
                    && value.getBytes(StandardCharsets.UTF_8).length <= 72
                    && LETTER_AND_DIGIT.matcher(value).matches();
        }
    }
}
