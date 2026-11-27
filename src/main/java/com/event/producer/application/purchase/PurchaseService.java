package com.event.producer.application.purchase;

import com.event.producer.application.shared.NotFoundException;
import com.event.producer.domain.purchase.Purchase;
import com.event.producer.domain.purchase.PurchaseRepository;
import com.event.producer.domain.purchase.PurchaseStatus;
import com.event.producer.domain.shared.DomainValidationException;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The operations on purchases. */
@RequiredArgsConstructor
public class PurchaseService {

    private final PurchaseRepository repository;
    private final Clock clock;

    /**
     * Saves a purchase attempt as {@code PENDING}. It does not call Kafka: the new row reaches the fraud analysis
     * through change data capture. The time is the server's: the analysis counts attempts in a time window, so a
     * client must not be able to choose it.
     */
    public Purchase request(UUID userId, String cardToken, BigDecimal amount) {
        return repository.save(new Purchase(UUID.randomUUID(), userId, cardToken, amount, clock.instant(),
                PurchaseStatus.PENDING));
    }

    public Purchase get(UUID id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Purchase not found: " + id));
    }

    /**
     * Applies a decision of the fraud analysis. Only the first one counts.
     *
     * @return whether this decision was applied
     */
    public boolean applyDecision(UUID id, PurchaseStatus decision, int attempts, Instant decidedAt) {
        if (decision == PurchaseStatus.PENDING) {
            throw new DomainValidationException("PENDING is not a decision");
        }
        return repository.decide(id, decision, attempts, decidedAt);
    }

    /**
     * Sends to review the purchases that have waited for a decision longer than the timeout. A purchase that cannot
     * be analysed in time is neither approved nor refused: someone has to look at it. It uses the same conditional
     * update as a decision, so a decision that arrives at the same moment, or another instance doing this, cannot
     * decide the purchase twice.
     *
     * @return the ids of the purchases this call moved to review
     */
    public List<UUID> reviewExpired(Duration timeout, int limit) {
        Instant now = clock.instant();
        return repository.findPendingBefore(now.minus(timeout), limit).stream()
                .filter(id -> repository.decide(id, PurchaseStatus.REVIEW, null, now))
                .toList();
    }
}
