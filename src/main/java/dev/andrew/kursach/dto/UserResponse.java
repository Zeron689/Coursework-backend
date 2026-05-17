package dev.andrew.kursach.dto;

import dev.andrew.kursach.entity.Role;

import java.util.UUID;

public record UserResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        int age,
        Role role
) {}
