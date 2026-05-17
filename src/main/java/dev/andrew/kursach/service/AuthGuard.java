package dev.andrew.kursach.service;

import dev.andrew.kursach.entity.Role;
import dev.andrew.kursach.entity.User;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotAuthorizedException;

@ApplicationScoped
public class AuthGuard {

    @Inject
    TokenService tokenService;

    @Inject
    UserService userService;

    public String extractToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new NotAuthorizedException(
                "Missing or invalid Authorization header"
            );
        }
        return authHeader.substring(7);
    }

    public User authenticate(String authHeader) {
        String token = extractToken(authHeader);
        return tokenService
            .getUserId(token)
            .map(userService::findById)
            .orElseThrow(() -> new NotAuthorizedException("Invalid token"));
    }

    public User requireAdmin(String authHeader) {
        User user = authenticate(authHeader);
        if (user.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Admin only");
        }
        return user; // <-- Вернули юзера
    }
}
