package com.event.producer.adapter.web.purchase;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

/** JSON body received by the API to request a purchase. The card is identified by its token, never by its number. */
public record PurchaseRequest(
        @NotNull UUID userId,
        @NotBlank String cardToken,
        @NotNull @Positive BigDecimal amount) {
}
