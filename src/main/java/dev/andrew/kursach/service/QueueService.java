package dev.andrew.kursach.service;

import dev.andrew.kursach.entity.Queue;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.list.ListCommands;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class QueueService {

    @Inject
    RedisDataSource redis;

    // ── Reads (called directly from resource) ────────────────────────────────

    public Queue getQueue(UUID queueId) {
        Queue q = Queue.findById(queueId);
        if (q == null) throw new NotFoundException("Queue not found");
        return q;
    }

    public int getPosition(UUID queueId, UUID userId) {
        int idx = members(queueId).indexOf(userId.toString());
        if (idx == -1) throw new NotFoundException("You are not in this queue");
        return idx + 1; // 1-based
    }

    public long getSize(UUID queueId) {
        return list().llen(key(queueId));
    }

    // ── Validation ──────────────────────────────────────────────────────────────

    public void validateJoin(UUID queueId, UUID userId) {
        Queue q = getQueue(queueId);
        if (q.isClosed()) throw new ForbiddenException("Queue is closed");
        if (members(queueId).contains(userId.toString())) {
            throw new IllegalArgumentException("Already in queue");
        }
    }

    public void validateOwner(UUID queueId, UUID userId) {
        if (!getQueue(queueId).getOwnerId().equals(userId)) {
            throw new ForbiddenException("Not the queue owner");
        }
    }

    // ── Queue mutations ─────────────────────────────────────────────────────────

    public void addToQueue(UUID queueId, UUID userId) {
        list().rpush(key(queueId), userId.toString());
    }

    public void removeHead(UUID queueId) {
        list().lpop(key(queueId));
    }

    public void removeUser(UUID queueId, UUID userId) {
        list().lrem(key(queueId), 1, userId.toString());
    }

    public List<String> getMemberIds(UUID queueId) {
        return members(queueId);
    }

    @Transactional
    public void closeQueue(UUID queueId) {
        getQueue(queueId).setClosed(true);
    }

    @Transactional
    public Queue createQueue(UUID ownerId, String name) {
        Queue q = new Queue();
        q.setOwnerId(ownerId);
        q.setName(name);
        q.persist();
        return q;
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private List<String> members(UUID queueId) {
        return list().lrange(key(queueId), 0, -1);
    }

    private String key(UUID queueId) {
        return "queue:" + queueId + ":members";
    }

    private ListCommands<String, String> list() {
        return redis.list(String.class);
    }
}
