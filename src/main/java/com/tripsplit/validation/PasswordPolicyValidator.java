package com.tripsplit.validation;

import com.tripsplit.annotation.StrongPassword;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

/**
 * Validates passwords against the application's password policy.
 * <p>
 * Requirements:
 * <ul>
 *   <li>Length: 8-128 characters</li>
 *   <li>At least one uppercase letter ({@code [A-Z]})</li>
 *   <li>At least one lowercase letter ({@code [a-z]})</li>
 *   <li>At least one digit ({@code [0-9]})</li>
 *   <li>At least one special character from the set:
 *       {@code !@#$%^&*()_+-=[]{}|;':\",./<>?}</li>
 *   <li>No whitespace characters</li>
 * </ul>
 */
public class PasswordPolicyValidator implements ConstraintValidator<StrongPassword, String> {

    // Pattern breakdown:
    // ^(?=.*[A-Z])          at least one uppercase
    // (?=.*[a-z])           at least one lowercase
    // (?=.*\d)              at least one digit
    // (?=.*[!@#$%^&*()_+\\-=\\[\\]{}|;':\",./<>?])  at least one special character
    // [\\S]{8,128}$         only non-whitespace, 8-128 chars
    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)" +
            "(?=.*[!@#$%^&*()_+\\-=\\[\\]{}|;':\",./<>?])" +
            "[\\S]{8,128}$"
    );

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        if (password == null) {
            return false;
        }
        return PASSWORD_PATTERN.matcher(password).matches();
    }
}
