package com.tripsplit.service;

import com.tripsplit.dto.request.LoginRequest;
import com.tripsplit.dto.request.RegisterRequest;
import com.tripsplit.dto.response.AuthResponse;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}
