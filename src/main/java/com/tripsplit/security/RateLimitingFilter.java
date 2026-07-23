package com.tripsplit.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tripsplit.dto.response.ApiResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * In-memory rate-limiting filter using the token-bucket algorithm.
 * <p>
 * Each unique client (identified by IP address or authenticated user ID) has a
 * token bucket that is replenished at a fixed rate. If the bucket is empty, the
 * request is rejected with {@code 429 Too Many Requests}.
 * <p>
 * <strong>Note:</strong> This is a single-instance solution. For multi-instance
 * deployments, replace this with a distributed rate limiter backed by Redis.
 */
@Slf4j
@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    private final ConcurrentMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();
    private final int capacity;
    private final int refillTokens;
    private final int refillPeriodSeconds;

    public RateLimitingFilter(
            @Value("${app.rate-limit.capacity:100}") int capacity,
            @Value("${app.rate-limit.refill-tokens:50}") int refillTokens,
            @Value("${app.rate-limit.refill-period-seconds:60}") int refillPeriodSeconds) {
        this.capacity = capacity;
        this.refillTokens = refillTokens;
        this.refillPeriodSeconds = refillPeriodSeconds;
        log.info("Rate limiter initialized: capacity={}, refill={} tokens/{}s",
                capacity, refillTokens, refillPeriodSeconds);
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        // Skip rate limiting for health checks and swagger
        String path = request.getRequestURI();
        if (path.contains("/health") || path.contains("/swagger") || path.contains("/api-docs")) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientId = resolveClientId(request);
        TokenBucket bucket = buckets.computeIfAbsent(clientId, k -> new TokenBucket(capacity, capacity));

        if (bucket.tryConsume()) {
            filterChain.doFilter(request, response);
        } else {
            log.warn("Rate limit exceeded for client: {}", clientId);

            ApiResponse<Void> apiResponse = ApiResponse.<Void>builder()
                    .success(false)
                    .status(HttpStatus.TOO_MANY_REQUESTS.value())
                    .errorCode("RATE_LIMIT_EXCEEDED")
                    .message("Too many requests. Please try again later.")
                    .timestamp(LocalDateTime.now())
                    .path(request.getRequestURI())
                    .build();

            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            mapper.writeValue(response.getWriter(), apiResponse);
        }
    }

    /**
     * Resolves a unique client identifier. Prefers the authenticated user ID
     * (if available) and falls back to the client IP address.
     */
    private String resolveClientId(HttpServletRequest request) {
        // If the user is already authenticated, use their ID for per-user rate limiting
        if (request.getUserPrincipal() != null) {
            return "user:" + request.getUserPrincipal().getName();
        }
        // Fall back to IP address
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            return "ip:" + xForwardedFor.split(",")[0].trim();
        }
        return "ip:" + request.getRemoteAddr();
    }

    /**
     * Token-bucket implementation. Thread-safe via {@code synchronized} on the
     * refill-and-consume operation.
     */
    private class TokenBucket {
        private final int capacity;
        private int tokens;
        private long lastRefillTimestamp;

        TokenBucket(int capacity, int initialTokens) {
            this.capacity = capacity;
            this.tokens = initialTokens;
            this.lastRefillTimestamp = System.currentTimeMillis();
        }

        /**
         * Attempts to consume one token from the bucket.
         *
         * @return {@code true} if a token was available and consumed,
         *         {@code false} if the bucket was empty
         */
        synchronized boolean tryConsume() {
            refill();

            if (tokens > 0) {
                tokens--;
                return true;
            }

            return false;
        }

        /**
         * Refills the bucket based on elapsed time since the last refill.
         */
        private void refill() {
            long now = System.currentTimeMillis();
            long elapsedMs = now - lastRefillTimestamp;

            if (elapsedMs < refillPeriodSeconds * 1000L) {
                return;
            }

            // Calculate how many complete periods have elapsed
            int periods = (int) (elapsedMs / (refillPeriodSeconds * 1000L));
            int newTokens = periods * refillTokens;

            if (newTokens > 0) {
                tokens = Math.min(capacity, tokens + newTokens);
                lastRefillTimestamp = now;
            }
        }
    }
}
