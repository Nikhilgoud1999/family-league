package com.familyleague.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.familyleague.dto.request.CreateUserRequest;
import com.familyleague.dto.response.UserResponse;
import com.familyleague.enums.Role;
import com.familyleague.security.JwtTokenProvider;
import com.familyleague.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.familyleague.config.SecurityConfig;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    // Prevents JpaConfig (@EnableJpaAuditing) from breaking the web-only context
    @MockBean
    private JpaMetamodelMappingContext jpaMetamodelMappingContext;

    // Mocking dependencies of JwtAuthenticationFilter so the real filter runs.
    // The real filter finds no valid token → passes through → @WithMockUser provides auth.
    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private UserDetailsService userDetailsService;

    private CreateUserRequest validRequest;

    @BeforeEach
    void setUp() {
        validRequest = new CreateUserRequest();
        validRequest.setUsername("testuser");
        validRequest.setEmail("test@example.com");
        validRequest.setPassword("SecurePass1");
        validRequest.setFirstName("Test");
        validRequest.setLastName("User");
        validRequest.setRole(Role.USER);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createUser_withValidRequest_returns201() throws Exception {
        UserResponse mockResponse = UserResponse.builder()
                .id(UUID.randomUUID())
                .username("testuser")
                .email("test@example.com")
                .role(Role.USER)
                .active(true)
                .build();

        when(userService.createUser(any())).thenReturn(mockResponse);

        mockMvc.perform(post("/v1/users")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.username").value("testuser"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createUser_withMissingEmail_returns422() throws Exception {
        validRequest.setEmail(null);

        mockMvc.perform(post("/v1/users")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @WithMockUser(roles = "USER")
    void createUser_asRegularUser_returns403() throws Exception {
        mockMvc.perform(post("/v1/users")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isForbidden());
    }
}
