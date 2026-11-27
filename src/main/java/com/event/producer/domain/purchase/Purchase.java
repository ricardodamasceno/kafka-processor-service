package com.event.producer.domain.purchase;

import com.event.producer.domain.shared.DomainValidationException;
import lombok.NonNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * An attempt to buy something with a card, and where the fraud analysis stands.
 * <p>
 * The card is identified only by a token. The card number never enters the system: the format rule below refuses
 * it, and the error message does not repeat what was sent.
 */
public record Purchase(
        @NonNull UUID id,
        @NonNull UUID userId,
        @NonNull String cardToken,
        @NonNull BigDecimal amount,
        @NonNull Instant occurredAt,
        @NonNull PurchaseStatus status) {

    private static final Pattern CARD_TOKEN = Pattern.compile("tok_[A-Za-z0-9_-]{1,60}");

    public Purchase {
        if (!CARD_TOKEN.matcher(cardToken).matches()) {
            throw new DomainValidationException("cardToken must be a token starting with tok_");
        }
        if (amount.signum() <= 0) {
            throw new DomainValidationException("amount must be greater than zero");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new DomainValidationException("amount must have at most 2 decimal places");
        }
        amount = amount.setScale(2);
    }
}
