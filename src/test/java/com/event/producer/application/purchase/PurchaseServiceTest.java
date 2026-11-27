package com.event.producer.application.purchase;

import com.event.producer.application.shared.NotFoundException;
import com.event.producer.domain.purchase.Purchase;
import com.event.producer.domain.purchase.PurchaseRepository;
import com.event.producer.domain.purchase.PurchaseStatus;
import com.event.producer.domain.shared.DomainValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PurchaseServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-26T12:00:00Z");

    @Mock
    private PurchaseRepository repository;

    private PurchaseService service;

    @BeforeEach
    void setUp() {
        service = new PurchaseService(repository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void aRequestIsSavedAsPendingWithTheServerTime() {
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        UUID userId = UUID.randomUUID();

        Purchase purchase = service.request(userId, "tok_abc", new BigDecimal("10.00"));

        assertEquals(userId, purchase.userId());
        assertEquals(NOW, purchase.occurredAt());
        assertEquals(PurchaseStatus.PENDING, purchase.status());
    }

    @Test
    void anInvalidRequestSavesNothing() {
        assertThrows(DomainValidationException.class,
                () -> service.request(UUID.randomUUID(), "tok_abc", BigDecimal.ZERO));

        verifyNoInteractions(repository);
    }

    @Test
    void anUnknownPurchaseIsNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.get(id));
    }

    @Test
    void aSecondDecisionIsReportedAsNotApplied() {
        UUID id = UUID.randomUUID();
        when(repository.decide(id, PurchaseStatus.BLOCKED, 6, NOW)).thenReturn(false);

        assertFalse(service.applyDecision(id, PurchaseStatus.BLOCKED, 6, NOW));
    }

    @Test
    void anExpiredPurchaseGoesToReviewWithoutAttempts() {
        UUID id = UUID.randomUUID();
        when(repository.findPendingBefore(NOW.minusSeconds(30), 100)).thenReturn(List.of(id));
        when(repository.decide(id, PurchaseStatus.REVIEW, null, NOW)).thenReturn(true);

        assertEquals(List.of(id), service.reviewExpired(Duration.ofSeconds(30), 100));
    }

    @Test
    void anExpiredPurchaseThatWasDecidedMeanwhileIsNotReported() {
        UUID decided = UUID.randomUUID();
        UUID expired = UUID.randomUUID();
        when(repository.findPendingBefore(NOW.minusSeconds(30), 100)).thenReturn(List.of(decided, expired));
        when(repository.decide(decided, PurchaseStatus.REVIEW, null, NOW)).thenReturn(false);
        when(repository.decide(expired, PurchaseStatus.REVIEW, null, NOW)).thenReturn(true);

        assertEquals(List.of(expired), service.reviewExpired(Duration.ofSeconds(30), 100));
    }

    @Test
    void pendingIsNotADecision() {
        assertThrows(DomainValidationException.class,
                () -> service.applyDecision(UUID.randomUUID(), PurchaseStatus.PENDING, 1, NOW));

        verifyNoInteractions(repository);
    }
}
