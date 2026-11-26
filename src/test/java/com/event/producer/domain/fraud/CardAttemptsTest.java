package com.event.producer.domain.fraud;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardAttemptsTest {

    private static final Duration WINDOW = Duration.ofMinutes(10);
    private static final Instant START = Instant.parse("2026-11-26T10:00:00Z");

    private static Instant minute(int minutes) {
        return START.plus(Duration.ofMinutes(minutes));
    }

    @Test
    void attemptsInsideTheWindowAreCounted() {
        CardAttempts attempts = CardAttempts.empty()
                .add(UUID.randomUUID(), minute(0), WINDOW)
                .add(UUID.randomUUID(), minute(10), WINDOW);

        assertEquals(2, attempts.count());
    }

    @Test
    void anAttemptOlderThanTheWindowIsRemoved() {
        CardAttempts attempts = CardAttempts.empty()
                .add(UUID.randomUUID(), minute(0), WINDOW)
                .add(UUID.randomUUID(), minute(11), WINDOW);

        assertEquals(1, attempts.count());
    }

    @Test
    void theSameAttemptCountsOnce() {
        UUID purchaseId = UUID.randomUUID();

        CardAttempts attempts = CardAttempts.empty()
                .add(purchaseId, minute(0), WINDOW)
                .add(purchaseId, minute(0), WINDOW);

        assertEquals(1, attempts.count());
    }

    @Test
    void aVeryLateAttemptDoesNotCount() {
        CardAttempts attempts = CardAttempts.empty()
                .add(UUID.randomUUID(), minute(30), WINDOW)
                .add(UUID.randomUUID(), minute(0), WINDOW);

        assertEquals(1, attempts.count());
        assertTrue(attempts.allBefore(minute(31)));
    }
}
