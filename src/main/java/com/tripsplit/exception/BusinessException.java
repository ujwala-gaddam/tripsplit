package com.tripsplit.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Generic exception thrown when a business rule or precondition is violated.
 * <p>
 * Use this for domain-level validation failures that do not map directly to
 * {@link BadRequestException}, {@link ResourceNotFoundException},
 * {@link DuplicateResourceException}, or {@link UnauthorizedException}.
 * </p>
 *
 * <pre>{@code
 * if (expense.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
 *     throw new BusinessException("Expense amount must be positive");
 * }
 * }</pre>
 */
@Getter
@ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    /**
     * Constructs a new business exception with a descriptive message.
     * The default HTTP status is {@link HttpStatus#UNPROCESSABLE_ENTITY} (422).
     *
     * @param message human-readable description of the violation
     */
    public BusinessException(String message) {
        super(message);
        this.status = HttpStatus.UNPROCESSABLE_ENTITY;
    }

    /**
     * Constructs a new business exception with a custom HTTP status and message.
     *
     * @param status  the HTTP status that should be returned to the client
     * @param message human-readable description of the violation
     */
    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    /**
     * Constructs a new business exception with a message and a cause.
     *
     * @param message human-readable description of the violation
     * @param cause   the root cause (e.g. an {@code IOException})
     */
    public BusinessException(String message, Throwable cause) {
        super(message, cause);
        this.status = HttpStatus.UNPROCESSABLE_ENTITY;
    }

    /**
     * Constructs a new business exception with a custom HTTP status, message, and cause.
     *
     * @param status  the HTTP status that should be returned to the client
     * @param message human-readable description of the violation
     * @param cause   the root cause
     */
    public BusinessException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }
}
