package dev.andrew.kursach.service;

import dev.andrew.kursach.dto.LoginRequest;
import dev.andrew.kursach.dto.RegisterRequest;
import dev.andrew.kursach.entity.Role;
import dev.andrew.kursach.entity.User;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.mindrot.jbcrypt.BCrypt;

@ApplicationScoped
public class AuthService {

    @Inject
    UserService userService;

    @Inject
    TokenService tokenService;

    @Transactional
    public String register(RegisterRequest req) {
        if (userService.existsByEmail(req.email())) {
            throw new IllegalArgumentException("Email already in use");
        }

        User user = new User();
        user.setFirstName(req.firstName());
        user.setLastName(req.lastName());
        user.setEmail(req.email());
        user.setPasswordHash(BCrypt.hashpw(req.password(), BCrypt.gensalt()));
        user.setAge(req.age());
        user.setRole(Role.USER);

        userService.save(user);
        return tokenService.generateAndStore(user.getId());
    }

    @Transactional
    public String login(LoginRequest req) {
        User user = userService.findByEmail(req.email());

        if (
            user == null ||
            !BCrypt.checkpw(req.password(), user.getPasswordHash())
        ) {
            throw new IllegalArgumentException("Invalid credentials");
        }

        return tokenService.generateAndStore(user.getId());
    }

    public void logout(String token) {
        tokenService.invalidate(token);
    }
}
