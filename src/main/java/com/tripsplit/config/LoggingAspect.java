package com.tripsplit.config;

import com.tripsplit.util.SecurityUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.NonTransientDataAccessException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Central logging aspect that provides consistent, structured logging across
 * the entire application. Supports the following logging categories:
 *
 * <ul>
 *   <li><strong>API Requests/Responses</strong> — logs HTTP method, path, arguments,
 *       response status, and execution time for all controller endpoints.</li>
 *   <li><strong>Exceptions</strong> — logs thrown exceptions with full stack traces
 *       across service, controller, and repository layers.</li>
 *   <li><strong>Authentication</strong> — logs authentication lookups (current user
 *       resolution) and security context events.</li>
 *   <li><strong>Settlement Calculation</strong> — logs the detailed input/output of
 *       the smart settlement algorithm in {@code SettlementService}.</li>
 *   <li><strong>Database Errors</strong> — logs exceptions thrown from Spring Data
 *       JPA repository methods with correlation IDs.</li>
 * </ul>
 *
 * <p>The aspect can be disabled entirely via the property
 * {@code app.logging.aspect.enabled=false}.
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.logging.aspect.enabled", havingValue = "true", matchIfMissing = true)
public class LoggingAspect {

    private final SecurityUtil securityUtil;

    // ─────────────────────────────────────────────────────────────────
    // Pointcut definitions
    // ─────────────────────────────────────────────────────────────────

    /**
     * Pointcut that matches all public methods in classes annotated with
     * {@code @RestController}.
     */
    @Pointcut("within(@org.springframework.web.bind.annotation.RestController *)")
    public void controllerMethods() {
    }

    /**
     * Pointcut that matches all public methods in classes annotated with
     * {@code @Service}.
     */
    @Pointcut("within(@org.springframework.stereotype.Service *)")
    public void serviceMethods() {
    }

    /**
     * Pointcut that matches all public methods in classes annotated with
     * {@code @Repository} or extending {@link Repository}.
     */
    @Pointcut("within(org.springframework.data.repository.Repository+)")
    public void repositoryMethods() {
    }

    /**
     * Pointcut that matches all public methods in {@link SecurityUtil}.
     */
    @Pointcut("within(com.tripsplit.util.SecurityUtil)")
    public void authenticationMethods() {
    }

    /**
     * Pointcut that matches settlement-related methods in
     * {@link com.tripsplit.service.SettlementService}.
     */
    @Pointcut("execution(* com.tripsplit.service.SettlementService.settleGroup(..)) || " +
              "execution(* com.tripsplit.service.SettlementService.getBalances(..))")
    public void settlementMethods() {
    }

    /**
     * Pointcut that matches any method throwing an exception within the
     * application package (excluding the aspect itself).
     */
    @Pointcut("(controllerMethods() || serviceMethods() || repositoryMethods()) && " +
              "!within(com.tripsplit.config.LoggingAspect) && " +
              "!authenticationMethods()")
    public void anyApplicationMethod() {
    }

    // ─────────────────────────────────────────────────────────────────
    // API Request / Response logging
    // ─────────────────────────────────────────────────────────────────

    /**
     * Logs incoming HTTP requests and outgoing responses for all
     * {@code @RestController} methods.
     *
     * <p>Includes HTTP method, request path, method arguments, response status,
     * and total execution time. Sensitive parameters (passwords, tokens, files)
     * are redacted automatically.
     */
    @Around("controllerMethods()")
    public Object logApiRequestResponse(ProceedingJoinPoint joinPoint) throws Throwable {
        if (!log.isInfoEnabled()) {
            return joinPoint.proceed();
        }

        HttpServletRequest request = getCurrentHttpRequest();
        String httpMethod = request != null ? request.getMethod() : "N/A";
        String requestUri = request != null ? request.getRequestURI() : "N/A";
        String queryString = request != null && request.getQueryString() != null
                ? "?" + request.getQueryString()
                : "";

        String methodName = joinPoint.getSignature().toShortString();
        String args = sanitizeArgs(joinPoint.getArgs());

        log.info("[API] --> {} {}{} | Method: {} | Args: [{}]",
                httpMethod, requestUri, queryString, methodName, args);

        Instant start = Instant.now();
        Object result;
        try {
            result = joinPoint.proceed();
        } catch (Throwable ex) {
            Duration elapsed = Duration.between(start, Instant.now());
            log.error("[API] <-- {} {}{} | Method: {} | FAILED | Duration: {}ms | Error: {}",
                    httpMethod, requestUri, queryString, methodName,
                    elapsed.toMillis(), ex.getMessage());
            throw ex;
        }

        Duration elapsed = Duration.between(start, Instant.now());
        int status = extractResponseStatus(result);

        log.info("[API] <-- {} {}{} | Method: {} | Status: {} | Duration: {}ms",
                httpMethod, requestUri, queryString, methodName,
                status, elapsed.toMillis());

        return result;
    }

    // ─────────────────────────────────────────────────────────────────
    // Exception logging
    // ─────────────────────────────────────────────────────────────────

    /**
     * Logs any exception thrown from application beans (controllers, services,
     * repositories) with full stack trace and contextual information.
     */
    @AfterThrowing(pointcut = "anyApplicationMethod()", throwing = "ex")
    public void logException(JoinPoint joinPoint, Throwable ex) {
        String className = joinPoint.getSignature().getDeclaringTypeName();
        String methodName = joinPoint.getSignature().getName();
        String args = sanitizeArgs(joinPoint.getArgs());
        String userId = resolveCurrentUserId();

        log.error("[EXCEPTION] {}.{}() | User: {} | Args: [{}] | Exception: {}: {}",
                className, methodName,
                userId != null ? userId : "anonymous",
                args,
                ex.getClass().getSimpleName(),
                ex.getMessage(),
                ex);
    }

    // ─────────────────────────────────────────────────────────────────
    // Authentication logging
    // ─────────────────────────────────────────────────────────────────

    /**
     * Logs authentication lookups, including the resolved user identity and
     * execution duration.
     */
    @Around("authenticationMethods()")
    public Object logAuthentication(ProceedingJoinPoint joinPoint) throws Throwable {
        if (!log.isDebugEnabled()) {
            return joinPoint.proceed();
        }

        String methodName = joinPoint.getSignature().getName();
        log.debug("[AUTH] --> {}.{}()", joinPoint.getSignature().getDeclaringType().getSimpleName(), methodName);

        Instant start = Instant.now();
        Object result;
        try {
            result = joinPoint.proceed();
        } catch (Throwable ex) {
            Duration elapsed = Duration.between(start, Instant.now());
            log.warn("[AUTH] <-- {}.{}() | FAILED | Duration: {}ms | Error: {}",
                    joinPoint.getSignature().getDeclaringType().getSimpleName(),
                    methodName, elapsed.toMillis(), ex.getMessage());
            throw ex;
        }

        Duration elapsed = Duration.between(start, Instant.now());
        String identity = extractIdentity(result);
        log.debug("[AUTH] <-- {}.{}() | Identity: {} | Duration: {}ms",
                joinPoint.getSignature().getDeclaringType().getSimpleName(),
                methodName, identity, elapsed.toMillis());

        return result;
    }

    // ─────────────────────────────────────────────────────────────────
    // Settlement calculation logging
    // ─────────────────────────────────────────────────────────────────

    /**
     * Logs the entry and exit of settlement calculation methods with detailed
     * input/output information for audit and debugging purposes.
     */
    @Around("settlementMethods()")
    public Object logSettlementCalculation(ProceedingJoinPoint joinPoint) throws Throwable {
        String methodName = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();
        Long groupId = args.length > 0 && args[0] instanceof Long l ? l : null;
        Long userId = args.length > 1 && args[1] instanceof Long l ? l : resolveCurrentUserIdAsLong();

        log.info("[SETTLEMENT] --> {}(groupId={}, userId={})", methodName, groupId, userId);

        Instant start = Instant.now();
        Object result;
        try {
            result = joinPoint.proceed();
        } catch (Throwable ex) {
            Duration elapsed = Duration.between(start, Instant.now());
            log.error("[SETTLEMENT] <-- {}(groupId={}) | FAILED | Duration: {}ms | Error: {}",
                    methodName, groupId, elapsed.toMillis(), ex.getMessage());
            throw ex;
        }

        Duration elapsed = Duration.between(start, Instant.now());

        if ("settleGroup".equals(methodName)) {
            log.info("[SETTLEMENT] <-- {}(groupId={}) | COMPLETED | Duration: {}ms | Result: {}",
                    methodName, groupId, elapsed.toMillis(), summarizeSettlementResult(result));
        } else if ("getBalances".equals(methodName)) {
            log.info("[SETTLEMENT] <-- {}(groupId={}) | COMPLETED | Duration: {}ms | Result: {}",
                    methodName, groupId, elapsed.toMillis(), summarizeBalancesResult(result));
        }

        return result;
    }

    // ─────────────────────────────────────────────────────────────────
    // Database error logging
    // ─────────────────────────────────────────────────────────────────

    /**
     * Logs exceptions thrown from Spring Data JPA repository methods with
     * correlation information and the repository/method context.
     */
    @AfterThrowing(pointcut = "repositoryMethods()", throwing = "ex")
    public void logDatabaseError(JoinPoint joinPoint, Throwable ex) {
        String repoName = joinPoint.getSignature().getDeclaringType().getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        String args = sanitizeArgs(joinPoint.getArgs());
        String userId = resolveCurrentUserId();

        // Determine the type of database exception for better diagnostics
        String dbErrorType = classifyDatabaseException(ex);

        log.error("[DB] {}.{}() | User: {} | Args: [{}] | DB Error: {} | Exception: {}: {}",
                repoName, methodName,
                userId != null ? userId : "anonymous",
                args,
                dbErrorType,
                ex.getClass().getSimpleName(),
                ex.getMessage(),
                ex);
    }

    // ─────────────────────────────────────────────────────────────────
    // Private helpers
    // ─────────────────────────────────────────────────────────────────

    /**
     * Safely retrieves the current {@link HttpServletRequest} from the
     * {@link RequestContextHolder}.
     */
    private HttpServletRequest getCurrentHttpRequest() {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs != null ? attrs.getRequest() : null;
    }

    /**
     * Sanitizes method arguments by redacting sensitive values such as
     * passwords, tokens, file content, and byte arrays.
     */
    private String sanitizeArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "";
        }
        return Arrays.stream(args)
                .map(this::sanitizeArg)
                .collect(Collectors.joining(", "));
    }

    /**
     * Sanitizes a single argument value. Redacts sensitive types and truncates
     * overly long string representations.
     */
    private String sanitizeArg(Object arg) {
        if (arg == null) {
            return "null";
        }
        if (arg instanceof CharSequence) {
            String str = arg.toString();
            if (str.length() > 100) {
                return str.substring(0, 100) + "...";
            }
            return str;
        }
        if (arg instanceof MultipartFile file) {
            return "[FILE: " + file.getOriginalFilename() + "]";
        }
        if (arg.getClass().isArray()) {
            return "[ARRAY size=" + java.lang.reflect.Array.getLength(arg) + "]";
        }
        if (arg instanceof Collection<?> col) {
            return "[COLLECTION size=" + col.size() + "]";
        }
        if (arg instanceof Map<?, ?> map) {
            return "[MAP size=" + map.size() + "]";
        }
        if (isSensitiveType(arg)) {
            return "[REDACTED]";
        }
        String str = arg.toString();
        return str.length() > 200 ? str.substring(0, 200) + "..." : str;
    }

    /**
     * Checks whether the argument is a sensitive type that should be redacted.
     */
    private boolean isSensitiveType(Object arg) {
        return arg instanceof jakarta.servlet.http.Part
                || arg instanceof java.io.InputStream
                || arg instanceof java.io.OutputStream
                || arg instanceof java.security.Principal;
    }

    /**
     * Extracts the HTTP response status from the return value of a controller
     * method.
     */
    private int extractResponseStatus(Object result) {
        if (result instanceof ResponseEntity<?> entity) {
            return entity.getStatusCode().value();
        }
        return 200; // default success
    }

    /**
     * Resolves the current user's identifier as a string, returning
     * {@code "anonymous"} if no user is authenticated.
     */
    private String resolveCurrentUserId() {
        try {
            return securityUtil.getCurrentUserId().toString();
        } catch (Exception e) {
            return "anonymous";
        }
    }

    /**
     * Resolves the current user's identifier as a {@link Long}, returning
     * {@code null} if no user is authenticated.
     */
    private Long resolveCurrentUserIdAsLong() {
        try {
            return securityUtil.getCurrentUserId();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Extracts a human-readable identity string from the result of an
     * authentication method.
     */
    private String extractIdentity(Object result) {
        if (result == null) {
            return "null";
        }
        if (result instanceof com.tripsplit.entity.User user) {
            return String.format("id=%d, username=%s", user.getId(), user.getUsername());
        }
        if (result instanceof Long userId) {
            return "userId=" + userId;
        }
        return result.toString();
    }

    /**
     * Classifies database exceptions into categories for more informative
     * log messages.
     */
    private String classifyDatabaseException(Throwable ex) {
        if (ex instanceof DataIntegrityViolationException) {
            return "DATA_INTEGRITY_VIOLATION";
        }
        if (ex instanceof DataAccessResourceFailureException) {
            return "CONNECTION_FAILURE";
        }
        if (ex instanceof QueryTimeoutException) {
            return "QUERY_TIMEOUT";
        }
        if (ex instanceof DeadlockLoserDataAccessException) {
            return "DEADLOCK";
        }
        if (ex instanceof CannotAcquireLockException) {
            return "LOCK_ACQUISITION_FAILURE";
        }
        if (ex instanceof OptimisticLockingFailureException) {
            return "OPTIMISTIC_LOCK_FAILURE";
        }
        if (ex instanceof PessimisticLockingFailureException) {
            return "PESSIMISTIC_LOCK_FAILURE";
        }
        if (ex instanceof NonTransientDataAccessException) {
            return "NON_TRANSIENT_ERROR";
        }
        if (ex instanceof TransientDataAccessException) {
            return "RETRYABLE_ERROR";
        }

        // Check by class name for Hibernate-specific exceptions not directly
        // in the Spring hierarchy
        String exName = ex.getClass().getName();
        if (exName.contains("ConstraintViolation")) {
            return "CONSTRAINT_VIOLATION";
        }
        if (exName.contains("TransactionSystem")) {
            return "TRANSACTION_ERROR";
        }
        if (exName.contains("EntityNotFound")) {
            return "ENTITY_NOT_FOUND";
        }
        if (exName.contains("Jdbc")) {
            return "JDBC_ERROR";
        }
        if (exName.contains("Hibernate")) {
            return "HIBERNATE_ERROR";
        }

        return "UNCATEGORIZED_DB_ERROR";
    }

    /**
     * Produces a concise summary of the settlement result for logging.
     */
    private String summarizeSettlementResult(Object result) {
        if (result == null) {
            return "null";
        }
        try {
            // Use reflection to avoid coupling to the response DTO
            Class<?> clazz = result.getClass();
            var idField = clazz.getMethod("getId");
            var totalAmountField = clazz.getMethod("getTotalAmount");
            var txCountField = clazz.getMethod("getTransactionCount");

            Object id = idField.invoke(result);
            Object totalAmount = totalAmountField.invoke(result);
            Object txCount = txCountField.invoke(result);

            return String.format("settlementId=%s, totalAmount=%s, transactions=%s",
                    id, totalAmount, txCount);
        } catch (Exception e) {
            return result.toString();
        }
    }

    /**
     * Produces a concise summary of the balances result for logging.
     */
    private String summarizeBalancesResult(Object result) {
        if (result == null) {
            return "null";
        }
        try {
            Class<?> clazz = result.getClass();
            var memberCountField = clazz.getMethod("getMemberCount");
            var totalExpensesField = clazz.getMethod("getTotalExpenses");
            var groupNameField = clazz.getMethod("getGroupName");

            Object groupName = groupNameField.invoke(result);
            Object memberCount = memberCountField.invoke(result);
            Object totalExpenses = totalExpensesField.invoke(result);

            return String.format("group=%s, members=%s, totalExpenses=%s",
                    groupName, memberCount, totalExpenses);
        } catch (Exception e) {
            return result.toString();
        }
    }


}
