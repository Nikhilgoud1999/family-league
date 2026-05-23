package com.familyleague.service;

import com.familyleague.dto.request.CreateUserRequest;
import com.familyleague.dto.response.AuthResponse;
import com.familyleague.dto.request.LoginRequest;

public interface AuthService {
    AuthResponse login(LoginRequest request);
    AuthResponse register(CreateUserRequest request);
}
