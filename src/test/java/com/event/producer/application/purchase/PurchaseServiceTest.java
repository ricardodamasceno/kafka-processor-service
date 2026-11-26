package com.event.producer.application.purchase;

import com.event.producer.domain.purchase.Purchase;
import com.event.producer.domain.shared.DomainValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class PurchaseServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-26T12:00:00Z");

    @Mock
    private PurchaseEventPublisher publisher;

    private PurchaseService service;

    @BeforeEach
    void setUp() {
        service = new PurchaseService(publisher, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void aRequestIsPublishedWithTheServerTime() {
        UUID userId = UUID.randomUUID();

        Purchase purchase = service.request(userId, "tok_abc", new BigDecimal("10.00"));

        assertEquals(userId, purchase.userId());
        assertEquals(NOW, purchase.occurredAt());
        verify(publisher).publish(purchase);
    }

    @Test
    void anInvalidRequestPublishesNothing() {
        assertThrows(DomainValidationException.class,
                () -> service.request(UUID.randomUUID(), "tok_abc", BigDecimal.ZERO));

        verifyNoInteractions(publisher);
    }
}
