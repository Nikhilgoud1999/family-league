package com.familyleague.service;

import com.familyleague.dto.request.CreateUserRequest;
import com.familyleague.dto.response.UserResponse;
import com.familyleague.entity.User;
import com.familyleague.enums.Role;
import com.familyleague.exception.BusinessException;
import com.familyleague.repository.UserRepository;
import com.familyleague.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    private CreateUserRequest request;

    @BeforeEach
    void setUp() {
        request = new CreateUserRequest();
        request.setUsername("alice");
        request.setEmail("alice@example.com");
        request.setPassword("password123");
        request.setRole(Role.USER);
    }

    @Test
    void createUser_success() {
        when(userRepository.existsByEmailAndDeletedFalse(any())).thenReturn(false);
        when(userRepository.existsByUsernameAndDeletedFalse(any())).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("hashed");

        User savedUser = User.builder()
                .username("alice")
                .email("alice@example.com")
                .passwordHash("hashed")
                .role(Role.USER)
                .active(true)
                .build();

        when(userRepository.save(any())).thenReturn(savedUser);

        UserResponse response = userService.createUser(request);

        assertThat(response.getUsername()).isEqualTo("alice");
        assertThat(response.getEmail()).isEqualTo("alice@example.com");
        verify(userRepository, times(1)).save(any());
    }

    @Test
    void createUser_duplicateEmail_throwsBusinessException() {
        when(userRepository.existsByEmailAndDeletedFalse("alice@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Email is already registered");

        verify(userRepository, never()).save(any());
    }
}
