package dev.andrew.kursach.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @Email @NotBlank String email,
        @Size(min = 8) @NotBlank String password,
        @Min(0) @Max(150) int age
) {}
