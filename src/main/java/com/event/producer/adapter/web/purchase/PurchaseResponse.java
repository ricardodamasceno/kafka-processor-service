package com.event.producer.adapter.web.purchase;

import java.util.UUID;

/** What the API answers when a purchase is accepted for analysis. */
public record PurchaseResponse(UUID purchaseId) {
}
