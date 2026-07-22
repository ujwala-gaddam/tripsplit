package com.tripsplit.util;

import com.tripsplit.entity.User;
import com.tripsplit.exception.ResourceNotFoundException;
import com.tripsplit.exception.UnauthorizedException;
import com.tripsplit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Utility to extract the currently authenticated user from the security context.
 * <p>
 * The principal in the {@link Authentication} object is expected to be the
 * username (email) of the authenticated user. A full JWT implementation would
 * set a custom {@code UserPrincipal} carrying the user ID directly.
 */
@Component
@RequiredArgsConstructor
public class SecurityUtil {

    private final UserRepository userRepository;

    /**
     * Returns the currently authenticated {@link User} entity.
     *
     * @throws UnauthorizedException if no user is authenticated
     */
    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new UnauthorizedException("No authenticated user found");
        }

        String username = authentication.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", "username", username));
    }

    /**
     * Returns the ID of the currently authenticated user.
     */
    public Long getCurrentUserId() {
        return getCurrentUser().getId();
    }
}
