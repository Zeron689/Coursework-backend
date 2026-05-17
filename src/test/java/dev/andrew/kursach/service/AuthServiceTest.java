package dev.andrew.kursach.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import dev.andrew.kursach.dto.LoginRequest;
import dev.andrew.kursach.dto.RegisterRequest;
import dev.andrew.kursach.entity.Role;
import dev.andrew.kursach.entity.User;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mindrot.jbcrypt.BCrypt;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    UserService userService;

    @Mock
    TokenService tokenService;

    @InjectMocks
    AuthService authService;

    // ── register ──────────────────────────────────────────────────────────────

    @Test
    void register_emailAlreadyExists_throws() {
        when(userService.existsByEmail("taken@test.com")).thenReturn(true);

        assertThatThrownBy(() ->
            authService.register(registerReq("taken@test.com"))
        )
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Email already in use");

        verify(userService, never()).save(any());
    }

    @Test
    void register_valid_savesUserWithHashedPassword() {
        when(userService.existsByEmail("new@test.com")).thenReturn(false);
        when(tokenService.generateAndStore(any())).thenReturn("tok");

        authService.register(registerReq("new@test.com"));

        verify(userService).save(
            argThat(
                u ->
                    !u.getPasswordHash().equals("password1") &&
                    BCrypt.checkpw("password1", u.getPasswordHash()) &&
                    u.getRole() == Role.USER
            )
        );
    }

    @Test
    void register_valid_returnsToken() {
        when(userService.existsByEmail(any())).thenReturn(false);
        when(tokenService.generateAndStore(any())).thenReturn(
            "generated-token"
        );

        assertThat(authService.register(registerReq("x@x.com"))).isEqualTo(
            "generated-token"
        );
    }

    // ── login ─────────────────────────────────────────────────────────────────

    @Test
    void login_userNotFound_throws() {
        when(userService.findByEmail("ghost@x.com")).thenReturn(null);

        assertThatThrownBy(() ->
            authService.login(new LoginRequest("ghost@x.com", "pass"))
        )
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Invalid credentials");
    }

    @Test
    void login_wrongPassword_throws() {
        User user = userWithHash(BCrypt.hashpw("correct", BCrypt.gensalt()));
        when(userService.findByEmail("x@x.com")).thenReturn(user);

        assertThatThrownBy(() ->
            authService.login(new LoginRequest("x@x.com", "wrong"))
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void login_valid_returnsToken() {
        User user = userWithHash(BCrypt.hashpw("correct", BCrypt.gensalt()));
        when(userService.findByEmail("x@x.com")).thenReturn(user);
        when(tokenService.generateAndStore(any())).thenReturn("login-token");

        assertThat(
            authService.login(new LoginRequest("x@x.com", "correct"))
        ).isEqualTo("login-token");
    }

    // ── logout ────────────────────────────────────────────────────────────────

    @Test
    void logout_delegatesToTokenService() {
        authService.logout("some-token");
        verify(tokenService).invalidate("some-token");
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private RegisterRequest registerReq(String email) {
        return new RegisterRequest("First", "Last", email, "password1", 25);
    }

    private User userWithHash(String hash) {
        User u = new User();
        u.setId(UUID.randomUUID());
        u.setPasswordHash(hash);
        return u;
    }
}
