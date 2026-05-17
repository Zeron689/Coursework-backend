package dev.andrew.kursach.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import dev.andrew.kursach.entity.Role;
import dev.andrew.kursach.entity.User;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotAuthorizedException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthGuardTest {

    @Mock
    TokenService tokenService;

    @Mock
    UserService userService;

    @InjectMocks
    AuthGuard authGuard;

    // ── extractToken ──────────────────────────────────────────────────────────

    @Test
    void extractToken_null_throws() {
        assertThatThrownBy(() -> authGuard.extractToken(null)).isInstanceOf(
            NotAuthorizedException.class
        );
    }

    @Test
    void extractToken_noBearer_throws() {
        assertThatThrownBy(() ->
            authGuard.extractToken("Basic dXNlcjpwYXNz")
        ).isInstanceOf(NotAuthorizedException.class);
    }

    @Test
    void extractToken_emptyBearer_throws() {
        assertThatThrownBy(() -> authGuard.extractToken("Bearer")).isInstanceOf(
            NotAuthorizedException.class
        );
    }

    @Test
    void extractToken_valid_returnsRawToken() {
        assertThat(authGuard.extractToken("Bearer abc123")).isEqualTo("abc123");
    }

    // ── authenticate ─────────────────────────────────────────────────────────

    @Test
    void authenticate_invalidToken_throws() {
        when(tokenService.getUserId("bad")).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
            authGuard.authenticate("Bearer bad")
        ).isInstanceOf(NotAuthorizedException.class);
    }

    @Test
    void authenticate_valid_returnsUser() {
        UUID id = UUID.randomUUID();
        User user = makeUser(id, Role.USER);
        when(tokenService.getUserId("good")).thenReturn(Optional.of(id));
        when(userService.findById(id)).thenReturn(user);

        assertThat(authGuard.authenticate("Bearer good")).isSameAs(user);
    }

    // ── requireAdmin ─────────────────────────────────────────────────────────

    @Test
    void requireAdmin_nonAdmin_throws() {
        UUID id = UUID.randomUUID();
        when(tokenService.getUserId("t")).thenReturn(Optional.of(id));
        when(userService.findById(id)).thenReturn(makeUser(id, Role.USER));

        assertThatThrownBy(() ->
            authGuard.requireAdmin("Bearer t")
        ).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void requireAdmin_admin_passes() {
        UUID id = UUID.randomUUID();
        when(tokenService.getUserId("t")).thenReturn(Optional.of(id));
        when(userService.findById(id)).thenReturn(makeUser(id, Role.ADMIN));

        assertThatNoException().isThrownBy(() ->
            authGuard.requireAdmin("Bearer t")
        );
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private User makeUser(UUID id, Role role) {
        User u = new User();
        u.setId(id);
        u.setRole(role);
        return u;
    }
}
