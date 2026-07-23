package com.tripsplit.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.XXssProtectionHeaderWriter;

/**
 * Central security configuration for the TripSplit API.
 * <p>
 * Enforces:
 * <ul>
 *   <li><strong>Stateless</strong> session management (JWT-based).</li>
 *   <li><strong>Security headers</strong> — HSTS, X-Content-Type-Options, X-Frame-Options,
 *       XSS Protection, Referrer-Policy, Content-Security-Policy (relaxed for Swagger).</li>
 *   <li><strong>Rate limiting</strong> via {@link RateLimitingFilter}.</li>
 *   <li><strong>JWT authentication</strong> via {@link JwtAuthenticationFilter}.</li>
 *   <li><strong>Role-based method security</strong> via {@code @PreAuthorize},
 *       {@code @PostAuthorize}, etc.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(
        securedEnabled = true,
        jsr250Enabled = true
)
public class SecurityConfig {

    private static final String[] WHITELISTED_URLS = {
            "/health",
            "/auth/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/api-docs/**",
            "/v3/api-docs/**"
    };

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RateLimitingFilter rateLimitingFilter;
    private final RestAuthenticationEntryPoint restAuthenticationEntryPoint;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
                          RateLimitingFilter rateLimitingFilter,
                          RestAuthenticationEntryPoint restAuthenticationEntryPoint) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.rateLimitingFilter = rateLimitingFilter;
        this.restAuthenticationEntryPoint = restAuthenticationEntryPoint;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // ── CORS ──────────────────────────────────────────────
                .cors(Customizer.withDefaults())

                // ── CSRF (stateless API, no need for CSRF) ───────────
                .csrf(csrf -> csrf.disable())

                // ── Stateless session management ─────────────────────
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // ── Authentication entry point (401 JSON response) ────
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(restAuthenticationEntryPoint))

                // ── Security Headers ──────────────────────────────────
                .headers(headers -> headers
                        // HSTS — instruct browsers to only use HTTPS for 1 year
                        .httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .maxAgeInSeconds(31536000))
                        // Prevent MIME-sniffing
                        .contentTypeOptions(Customizer.withDefaults())
                        // Prevent clickjacking (DENY)
                        .frameOptions(frame -> frame.deny())
                        // XSS Protection
                        .xssProtection(xss -> xss
                                .headerValue(XXssProtectionHeaderWriter.HeaderValue.ENABLED_MODE_BLOCK))
                        // Referrer-Policy: no-referrer
                        .referrerPolicy(referrer -> referrer
                                .policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter
                                        .ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                        // Content-Security-Policy — relaxed for Swagger UI
                        .contentSecurityPolicy(csp -> csp
                                .policyDirectives("default-src 'self'; " +
                                        "script-src 'self' 'unsafe-inline' 'unsafe-eval'; " +
                                        "style-src 'self' 'unsafe-inline'; " +
                                        "img-src 'self' data:; " +
                                        "font-src 'self' data:;"))
                )

                // ── Request Authorization ─────────────────────────────
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(WHITELISTED_URLS).permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )

                // ── Filters ───────────────────────────────────────────
                // Add rate limiter before JWT filter so unauthenticated clients
                // are also rate-limited
                .addFilterBefore(rateLimitingFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * Exposes the {@link AuthenticationManager} for programmatic authentication
     * (e.g., in the authentication controller for login).
     */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    /**
     * Password encoder using BCrypt with strength 12 (production-grade).
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}
