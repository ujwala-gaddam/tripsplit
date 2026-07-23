package com.tripsplit.util;

import com.tripsplit.entity.User;
import com.tripsplit.exception.UnauthorizedException;
import com.tripsplit.security.UserPrincipal;
import com.tripsplit.repository.UserRepository;
import com.tripsplit.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Utility to extract the currently authenticated user from the security context.
 * <p>
 * The principal in the {@link Authentication} object is a {@link UserPrincipal}
 * which is set by the {@code JwtAuthenticationFilter} during token validation.
 * This avoids a database round-trip on every request.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SecurityUtil {

    private final UserRepository userRepository;

    /**
     * Returns the currently authenticated {@link UserPrincipal}.
     *
     * @throws UnauthorizedException if no user is authenticated
     */
    public UserPrincipal getCurrentPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new UnauthorizedException("No authenticated user found");
        }
        return principal;
    }

    /**
     * Returns the ID of the currently authenticated user from the
     * {@link UserPrincipal} stored in the security context.
     */
    public Long getCurrentUserId() {
        return getCurrentPrincipal().getId();
    }

    /**
     * Returns the email of the currently authenticated user from the
     * {@link UserPrincipal} stored in the security context.
     */
    public String getCurrentUserEmail() {
        return getCurrentPrincipal().getEmail();
    }

    /**
     * Returns the username of the currently authenticated user from the
     * {@link UserPrincipal} stored in the security context.
     */
    public String getCurrentUsername() {
        return getCurrentPrincipal().getUsername();
    }

    /**
     * Returns the currently authenticated {@link User} entity.
     * <p>
     * Unlike the other methods, this performs a database lookup.
     * Prefer {@link #getCurrentPrincipal()} for most use cases.
     *
     * @throws UnauthorizedException if no user is authenticated
     */
    public User getCurrentUser() {
        UserPrincipal principal = getCurrentPrincipal();
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", principal.getId()));
    }

    /**
     * Checks whether the currently authenticated user has a specific role.
     */
    public boolean hasRole(String role) {
        return getCurrentPrincipal().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }
}
