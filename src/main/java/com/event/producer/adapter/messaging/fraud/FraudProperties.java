package com.event.producer.adapter.messaging.fraud;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Fraud analysis settings read from {@code application.yml} (prefix {@code app.fraud}).
 *
 * @param window how far back the attempts of a card are counted
 */
@Validated
@ConfigurationProperties(prefix = "app.fraud")
public record FraudProperties(@NotNull Duration window) {

    public FraudProperties {
        if (window != null && (window.isZero() || window.isNegative())) {
            throw new IllegalArgumentException("app.fraud.window must be greater than zero");
        }
    }
}
