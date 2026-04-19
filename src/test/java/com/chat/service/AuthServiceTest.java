package com.chat.service;

import com.chat.dto.AuthRequest;
import com.chat.dto.AuthResponse;
import com.chat.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AuthServiceTest {

    @Autowired
    AuthService authService;

    private RegisterRequest buildRegister(String username) {
        RegisterRequest req = new RegisterRequest();
        req.setUsername(username);
        req.setEmail(username + "@example.com");
        req.setPassword("password123");
        return req;
    }

    @Test
    void register_succeeds() {
        AuthResponse response = authService.register(buildRegister("alice"));

        assertThat(response.getToken()).isNotBlank();
        assertThat(response.getUsername()).isEqualTo("alice");
        assertThat(response.getUserId()).isNotNull();
    }

    @Test
    void register_duplicateUsername_throws() {
        authService.register(buildRegister("bob"));

        assertThatThrownBy(() -> authService.register(buildRegister("bob")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Username already taken");
    }

    @Test
    void register_duplicateEmail_throws() {
        RegisterRequest first = buildRegister("carol");
        authService.register(first);

        RegisterRequest second = buildRegister("carol2");
        second.setEmail("carol@example.com");

        assertThatThrownBy(() -> authService.register(second))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Email already registered");
    }

    @Test
    void login_succeeds() {
        authService.register(buildRegister("dave"));

        AuthRequest loginReq = new AuthRequest();
        loginReq.setUsername("dave");
        loginReq.setPassword("password123");

        AuthResponse response = authService.login(loginReq);

        assertThat(response.getToken()).isNotBlank();
        assertThat(response.getUsername()).isEqualTo("dave");
    }

    @Test
    void login_wrongPassword_throws() {
        authService.register(buildRegister("eve"));

        AuthRequest loginReq = new AuthRequest();
        loginReq.setUsername("eve");
        loginReq.setPassword("wrongpassword");

        assertThatThrownBy(() -> authService.login(loginReq))
                .isInstanceOf(Exception.class);
    }
}
