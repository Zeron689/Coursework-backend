package dev.andrew.kursach.service;

import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.value.SetArgs;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class TokenService {

    private static final int TOKEN_LENGTH = 64;
    private static final Duration TOKEN_TTL = Duration.ofDays(30);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String CHARS =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

    @Inject
    RedisDataSource redis;

    public String generateAndStore(UUID userId) {
        String token = generateToken();
        redis
            .value(String.class)
            .set(toKey(token), userId.toString(), new SetArgs().ex(TOKEN_TTL));
        return token;
    }

    public Optional<UUID> getUserId(String token) {
        String value = redis.value(String.class).get(toKey(token));
        return Optional.ofNullable(value).map(UUID::fromString);
    }

    public void invalidate(String token) {
        redis.key().del(toKey(token));
    }

    private String toKey(String token) {
        return "token:" + token;
    }

    private String generateToken() {
        StringBuilder sb = new StringBuilder(TOKEN_LENGTH);
        for (int i = 0; i < TOKEN_LENGTH; i++) {
            sb.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }
        return sb.toString();
    }
}
