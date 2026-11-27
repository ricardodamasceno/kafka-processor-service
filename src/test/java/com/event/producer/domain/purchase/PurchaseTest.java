package com.event.producer.domain.purchase;

import com.event.producer.domain.shared.DomainValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PurchaseTest {

    private static Purchase purchase(String cardToken, String amount) {
        return new Purchase(UUID.randomUUID(), UUID.randomUUID(), cardToken, new BigDecimal(amount),
                Instant.parse("2026-11-26T12:00:00Z"), PurchaseStatus.PENDING);
    }

    @Test
    void theAmountIsScaledToTwoDecimals() {
        assertEquals(new BigDecimal("10.50"), purchase("tok_abc", "10.5").amount());
    }

    @Test
    void aCardNumberIsRefusedAndNotRepeatedInTheError() {
        DomainValidationException error = assertThrows(DomainValidationException.class,
                () -> purchase("4111111111111111", "10.00"));

        assertFalse(error.getMessage().contains("4111"));
    }

    @Test
    void anEmptyTokenIsRefused() {
        assertThrows(DomainValidationException.class, () -> purchase("tok_", "10.00"));
    }

    @Test
    void anInvalidAmountIsRefused() {
        assertThrows(DomainValidationException.class, () -> purchase("tok_abc", "0"));
        assertThrows(DomainValidationException.class, () -> purchase("tok_abc", "-1"));
        assertThrows(DomainValidationException.class, () -> purchase("tok_abc", "1.001"));
    }
}
