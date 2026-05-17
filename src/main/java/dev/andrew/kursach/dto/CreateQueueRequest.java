package dev.andrew.kursach.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateQueueRequest(@NotBlank String name) {}
