package com.familyleague.service;

import com.familyleague.dto.request.CreateUserRequest;
import com.familyleague.dto.request.UpdateUserRequest;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.dto.response.UserResponse;

import java.util.UUID;

public interface UserService {

    UserResponse createUser(CreateUserRequest request);

    UserResponse getUserById(UUID id);

    PagedResponse<UserResponse> getAllUsers(int page, int size, String sortBy, String sortDir, String search);

    UserResponse updateUser(UUID id, UpdateUserRequest request);

    void deleteUser(UUID id);

    UserResponse getCurrentUser(String email);
}
