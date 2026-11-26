package com.event.producer.domain.fraud;

import lombok.NonNull;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The recent purchase attempts of one card: when each one happened, by purchase id.
 * <p>
 * Immutable. Keeping the ids makes a repeated attempt count once, and keeping the times says which attempts
 * left the window, which a plain counter could not.
 */
public record CardAttempts(@NonNull Map<UUID, Instant> attempts) {

    public CardAttempts {
        attempts = Map.copyOf(attempts);
    }

    public static CardAttempts empty() {
        return new CardAttempts(Collections.emptyMap());
    }

    /**
     * A copy with the attempt added, without the ones older than the window. The window ends at the most recent
     * attempt known, so an attempt that arrives late does not bring old ones back.
     */
    public CardAttempts add(UUID purchaseId, Instant occurredAt, Duration window) {
        Map<UUID, Instant> updated = new HashMap<>(attempts);
        updated.put(purchaseId, occurredAt);
        Instant windowStart = Collections.max(updated.values()).minus(window);
        updated.values().removeIf(time -> time.isBefore(windowStart));
        return new CardAttempts(updated);
    }

    public int count() {
        return attempts.size();
    }

    /** True when no attempt happened at or after the instant, so nothing here matters any more. */
    public boolean allBefore(Instant instant) {
        return attempts.values().stream().allMatch(time -> time.isBefore(instant));
    }
}
