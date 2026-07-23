package com.tripsplit.annotation;

import com.tripsplit.validation.PasswordPolicyValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * Validates that a password meets the application's password policy requirements:
 * <ul>
 *   <li>At least 8 characters long</li>
 *   <li>At most 128 characters long</li>
 *   <li>Contains at least one uppercase letter</li>
 *   <li>Contains at least one lowercase letter</li>
 *   <li>Contains at least one digit</li>
 *   <li>Contains at least one special character (!@#$%^&*()_+-=[]{}|;':\",./&lt;&gt;?)</li>
 *   <li>Does not contain whitespace</li>
 * </ul>
 */
@Documented
@Constraint(validatedBy = PasswordPolicyValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface StrongPassword {

    String message() default """
            Password must be 8-128 characters long and contain at least one \
            uppercase letter, one lowercase letter, one digit, and one special character""";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
