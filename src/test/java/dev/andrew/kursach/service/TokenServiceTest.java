package dev.andrew.kursach.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.keys.KeyCommands;
import io.quarkus.redis.datasource.value.SetArgs;
import io.quarkus.redis.datasource.value.ValueCommands;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TokenServiceTest {

    @Mock
    RedisDataSource redis;

    @InjectMocks
    TokenService tokenService;

    @Mock
    ValueCommands<String, String> valueCommands;

    @Mock
    KeyCommands<String> keyCommands;

    @BeforeEach
    void setup() {
        // lenient: not every test exercises both redis.value() and redis.key()
        lenient().when(redis.value(String.class)).thenReturn(valueCommands);
        lenient().when(redis.key()).thenReturn(keyCommands);
    }

    // ── generateAndStore ─────────────────────────────────────────────────────

    @Test
    void generateAndStore_returnsTokenOf64Chars() {
        UUID userId = UUID.randomUUID();
        String token = tokenService.generateAndStore(userId);

        assertThat(token).hasSize(64).matches("[A-Za-z0-9]+");
    }

    @Test
    void generateAndStore_storesUserIdUnderTokenKey() {
        UUID userId = UUID.randomUUID();
        String token = tokenService.generateAndStore(userId);

        verify(valueCommands).set(
            eq("token:" + token),
            eq(userId.toString()),
            any(SetArgs.class)
        );
    }

    @Test
    void generateAndStore_eachCallProducesUniqueToken() {
        UUID userId = UUID.randomUUID();

        String t1 = tokenService.generateAndStore(userId);
        String t2 = tokenService.generateAndStore(userId);

        assertThat(t1).isNotEqualTo(t2);
    }

    // ── getUserId ─────────────────────────────────────────────────────────────

    @Test
    void getUserId_validToken_returnsUUID() {
        UUID userId = UUID.randomUUID();
        when(valueCommands.get("token:valid")).thenReturn(userId.toString());

        Optional<UUID> result = tokenService.getUserId("valid");

        assertThat(result).contains(userId);
    }

    @Test
    void getUserId_unknownToken_returnsEmpty() {
        when(valueCommands.get("token:unknown")).thenReturn(null);

        assertThat(tokenService.getUserId("unknown")).isEmpty();
    }

    // ── invalidate ────────────────────────────────────────────────────────────

    @Test
    void invalidate_deletesCorrectKey() {
        tokenService.invalidate("mytoken");
        verify(keyCommands).del("token:mytoken");
    }
}
