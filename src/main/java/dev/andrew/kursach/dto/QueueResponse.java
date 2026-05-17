package dev.andrew.kursach.dto;

import java.util.UUID;

public record QueueResponse(UUID id, UUID ownerId, String name, boolean closed, long size) {}
