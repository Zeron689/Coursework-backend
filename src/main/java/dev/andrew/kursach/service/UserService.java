package dev.andrew.kursach.service;

import dev.andrew.kursach.entity.User;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.UUID;

@ApplicationScoped
public class UserService {

    public boolean existsByEmail(String email) {
        return User.count("email", email) > 0;
    }

    public User findByEmail(String email) {
        return User.find("email", email).firstResult();
    }

    public User findById(UUID id) {
        return User.findById(id);
    }

    @Transactional
    public void save(User user) {
        user.persist();
    }
}
