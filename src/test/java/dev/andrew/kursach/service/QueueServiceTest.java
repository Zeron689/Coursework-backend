package dev.andrew.kursach.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import dev.andrew.kursach.entity.Queue;
import io.quarkus.panache.mock.PanacheMock;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.list.ListCommands;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

@QuarkusTest
@SuppressWarnings("unchecked")
class QueueServiceTest {

    @InjectMock
    RedisDataSource redis;

    @Inject
    QueueService queueService;

    private final ListCommands<String, String> list = Mockito.mock(
        ListCommands.class
    );

    @BeforeEach
    void setup() {
        PanacheMock.mock(Queue.class);
        Mockito.reset(list);
        when(redis.list(String.class)).thenReturn(list);
    }

    @AfterEach
    void teardown() {
        PanacheMock.reset();
    }

    // ── getQueue ──────────────────────────────────────────────────────────────

    @Test
    void getQueue_notFound_throws() {
        UUID id = UUID.randomUUID();
        when(Queue.findById(id)).thenReturn(null);

        assertThatThrownBy(() -> queueService.getQueue(id)).isInstanceOf(
            NotFoundException.class
        );
    }

    @Test
    void getQueue_found_returnsQueue() {
        UUID id = UUID.randomUUID();
        Queue q = openQueue(UUID.randomUUID());
        when(Queue.findById(id)).thenReturn(q);

        assertThat(queueService.getQueue(id)).isSameAs(q);
    }

    // ── getPosition ───────────────────────────────────────────────────────────

    @Test
    void getPosition_firstInQueue_returns1() {
        UUID queueId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(list.lrange(anyString(), anyLong(), anyLong())).thenReturn(
            List.of(userId.toString(), "other")
        );

        assertThat(queueService.getPosition(queueId, userId)).isEqualTo(1);
    }

    @Test
    void getPosition_secondInQueue_returns2() {
        UUID queueId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(list.lrange(anyString(), anyLong(), anyLong())).thenReturn(
            List.of("other", userId.toString())
        );

        assertThat(queueService.getPosition(queueId, userId)).isEqualTo(2);
    }

    @Test
    void getPosition_notInQueue_throws() {
        UUID queueId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(list.lrange(anyString(), anyLong(), anyLong())).thenReturn(
            List.of()
        );

        assertThatThrownBy(() ->
            queueService.getPosition(queueId, userId)
        ).isInstanceOf(NotFoundException.class);
    }

    // ── getSize ───────────────────────────────────────────────────────────────

    @Test
    void getSize_returnsLlen() {
        UUID queueId = UUID.randomUUID();
        when(list.llen("queue:" + queueId + ":members")).thenReturn(5L);

        assertThat(queueService.getSize(queueId)).isEqualTo(5L);
    }

    // ── validateJoin ──────────────────────────────────────────────────────────

    @Test
    void validateJoin_queueNotFound_throws() {
        UUID queueId = UUID.randomUUID();
        when(Queue.findById(queueId)).thenReturn(null);

        assertThatThrownBy(() ->
            queueService.validateJoin(queueId, UUID.randomUUID())
        ).isInstanceOf(NotFoundException.class);
    }

    @Test
    void validateJoin_closedQueue_throws() {
        UUID queueId = UUID.randomUUID();
        Queue q = new Queue();
        q.setClosed(true);
        when(Queue.findById(queueId)).thenReturn(q);

        assertThatThrownBy(() ->
            queueService.validateJoin(queueId, UUID.randomUUID())
        )
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("closed");
    }

    @Test
    void validateJoin_alreadyInQueue_throws() {
        UUID queueId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(Queue.findById(queueId)).thenReturn(openQueue(UUID.randomUUID()));
        when(list.lrange(anyString(), anyLong(), anyLong())).thenReturn(
            List.of(userId.toString())
        );

        assertThatThrownBy(() -> queueService.validateJoin(queueId, userId))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Already");
    }

    @Test
    void validateJoin_valid_passes() {
        UUID queueId = UUID.randomUUID();
        when(Queue.findById(queueId)).thenReturn(openQueue(UUID.randomUUID()));
        when(list.lrange(anyString(), anyLong(), anyLong())).thenReturn(
            List.of()
        );

        assertThatNoException().isThrownBy(() ->
            queueService.validateJoin(queueId, UUID.randomUUID())
        );
    }

    // ── validateOwner ─────────────────────────────────────────────────────────

    @Test
    void validateOwner_notOwner_throws() {
        UUID queueId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        when(Queue.findById(queueId)).thenReturn(openQueue(ownerId));

        assertThatThrownBy(() ->
            queueService.validateOwner(queueId, UUID.randomUUID())
        ).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void validateOwner_isOwner_passes() {
        UUID queueId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        when(Queue.findById(queueId)).thenReturn(openQueue(ownerId));

        assertThatNoException().isThrownBy(() ->
            queueService.validateOwner(queueId, ownerId)
        );
    }

    // ── addToQueue / removeHead / removeUser ─────────────────────────────────

    @Test
    void addToQueue_callsRpush() {
        UUID queueId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        queueService.addToQueue(queueId, userId);

        verify(list).rpush(
            eq("queue:" + queueId + ":members"),
            eq(userId.toString())
        );
    }

    @Test
    void removeHead_callsLpop() {
        UUID queueId = UUID.randomUUID();

        queueService.removeHead(queueId);

        verify(list).lpop("queue:" + queueId + ":members");
    }

    @Test
    void removeUser_callsLremWithCount1() {
        UUID queueId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        queueService.removeUser(queueId, userId);

        verify(list).lrem(
            eq("queue:" + queueId + ":members"),
            eq(1L),
            eq(userId.toString())
        );
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private Queue openQueue(UUID ownerId) {
        Queue q = new Queue();
        q.setOwnerId(ownerId);
        q.setClosed(false);
        return q;
    }
}
