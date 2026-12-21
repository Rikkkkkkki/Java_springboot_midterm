package com.tatia.ecommerce.controller;

import com.tatia.ecommerce.config.SecurityConfig;
import com.tatia.ecommerce.dto.UserResponse;
import com.tatia.ecommerce.entity.Role;
import com.tatia.ecommerce.entity.User;
import com.tatia.ecommerce.repository.UserRepository;
import com.tatia.ecommerce.security.DatabaseUserDetailsService;
import com.tatia.ecommerce.security.SecurityErrorHandler;
import com.tatia.ecommerce.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProfileController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class, DatabaseUserDetailsService.class})
class ProfileControllerTest {

    private final MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    @Autowired
    ProfileControllerTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @BeforeEach
    void storeUserWithHashedPassword() {
        User user = new User();
        user.setId(1L);
        user.setName("Tatia");
        user.setEmail("tatia@example.com");
        user.setPassword(new BCryptPasswordEncoder().encode("secret123"));
        user.setRole(Role.CUSTOMER);
        when(userRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());
        when(userRepository.findByEmailIgnoreCase("tatia@example.com")).thenReturn(Optional.of(user));
    }

    @Test
    void returnsProfileForValidDatabaseCredentials() throws Exception {
        when(userService.getByEmail("tatia@example.com")).thenReturn(
                new UserResponse(1L, "Tatia", "tatia@example.com", Role.CUSTOMER, LocalDateTime.now()));

        mockMvc.perform(get("/api/profile").with(httpBasic("tatia@example.com", "secret123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("tatia@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void returns401ForWrongPassword() throws Exception {
        mockMvc.perform(get("/api/profile").with(httpBasic("tatia@example.com", "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(userService);
    }

    @Test
    void returns401ForUnknownUser() throws Exception {
        mockMvc.perform(get("/api/profile").with(httpBasic("nobody@example.com", "secret123")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returns401WithoutCredentials() throws Exception {
        mockMvc.perform(get("/api/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.path").value("/api/profile"));
    }
}
