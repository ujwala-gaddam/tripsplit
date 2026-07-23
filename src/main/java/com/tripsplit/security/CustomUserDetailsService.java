package com.tripsplit.security;

import com.tripsplit.entity.User;
import com.tripsplit.exception.ResourceNotFoundException;
import com.tripsplit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Spring Security {@link UserDetailsService} that loads user details by username
 * (supports login via username or email).
 * <p>
 * Returns a {@link UserPrincipal} which is then stored in the security context
 * for the duration of the request.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    /**
     * Locates the user by username or email and returns a {@link UserPrincipal}.
     *
     * @param usernameOrEmail the username or email address
     * @return the fully populated {@link UserPrincipal}
     * @throws UsernameNotFoundException if the user could not be found
     */
    @Override
    @Transactional(readOnly = true)
    public UserPrincipal loadUserByUsername(String usernameOrEmail) throws UsernameNotFoundException {
        User user = userRepository.findByUsernameOrEmail(usernameOrEmail)
                .orElseThrow(() -> {
                    log.warn("Login attempt with unknown username/email: {}", usernameOrEmail);
                    return new UsernameNotFoundException(
                            "Invalid username/email or password.");
                });

        log.debug("User loaded: {} (id={}, roles={})",
                user.getUsername(), user.getId(), user.getRoles());

        return UserPrincipal.create(user);
    }

    /**
     * Convenience method to load a {@link UserPrincipal} by user ID.
     * Useful when a refresh token or internal operation provides an ID directly.
     */
    @Transactional(readOnly = true)
    public UserPrincipal loadUserById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        log.debug("User loaded by ID: {} (id={}, roles={})",
                user.getUsername(), user.getId(), user.getRoles());

        return UserPrincipal.create(user);
    }
}
