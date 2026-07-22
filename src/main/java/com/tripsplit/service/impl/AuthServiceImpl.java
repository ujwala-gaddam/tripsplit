package com.tripsplit.service.impl;

import com.tripsplit.dto.request.LoginRequest;
import com.tripsplit.dto.request.RegisterRequest;
import com.tripsplit.dto.response.AuthResponse;
import com.tripsplit.entity.User;
import com.tripsplit.exception.BadRequestException;
import com.tripsplit.security.JwtService;
import com.tripsplit.service.AuthService;
import com.tripsplit.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserService userService;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        User user = userService.createUser(
                request.getFullName(),
                request.getEmail(),
                request.getPassword()
        );

        String token = jwtService.generateToken(user);
        long expiresIn = jwtService.getExpirationMs();

        log.info("User registered and logged in: {}", user.getEmail());

        return buildAuthResponse(user, token, expiresIn);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail().trim().toLowerCase(),
                            request.getPassword()
                    )
            );
        } catch (BadCredentialsException e) {
            log.warn("Login failed for email: {}", request.getEmail());
            throw new BadRequestException("Invalid email or password");
        }

        User user = userService.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    log.warn("Login failed - user not found: {}", request.getEmail());
                    return new BadRequestException("Invalid email or password");
                });

        String token = jwtService.generateToken(user);
        long expiresIn = jwtService.getExpirationMs();

        log.info("User logged in: {}", user.getEmail());

        return buildAuthResponse(user, token, expiresIn);
    }

    private AuthResponse buildAuthResponse(User user, String token, long expiresIn) {
        AuthResponse.UserInfo userInfo = AuthResponse.UserInfo.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .build();

        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(expiresIn)
                .user(userInfo)
                .build();
    }
}
