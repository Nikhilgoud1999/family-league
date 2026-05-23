package com.familyleague.service.impl;

import com.familyleague.dto.request.CreateUserRequest;
import com.familyleague.dto.request.LoginRequest;
import com.familyleague.dto.response.AuthResponse;
import com.familyleague.enums.Role;
import com.familyleague.repository.UserRepository;
import com.familyleague.security.JwtTokenProvider;
import com.familyleague.service.AuthService;
import com.familyleague.service.EmailService;
import com.familyleague.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final UserService userService;
    private final UserRepository userRepository;
    private final EmailService emailService;

    @Override
    public AuthResponse login(LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getIdentifier(), request.getPassword())
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
        String token = tokenProvider.generateToken(auth);
        log.info("User authenticated: {}", request.getIdentifier());

        return AuthResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getExpirationMs())
                .user(userService.getCurrentUser(auth.getName()))
                .build();
    }

    @Override
    public AuthResponse register(CreateUserRequest request) {
        request.setRole(Role.USER);
        userService.createUser(request);

        userRepository.findByEmailAndDeletedFalse(request.getEmail())
                .ifPresent(user -> {
                    try {
                        emailService.sendWelcomeEmail(user);
                    } catch (Exception e) {
                        log.warn("Welcome email failed for {}: {}", request.getEmail(), e.getMessage());
                    }
                });

        LoginRequest login = new LoginRequest();
        login.setIdentifier(request.getEmail());
        login.setPassword(request.getPassword());
        return login(login);
    }
}
