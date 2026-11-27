package com.event.producer.domain.fraud;

import com.event.producer.domain.shared.DomainValidationException;

/**
 * Decides by how many attempts the card made in the window, counting the one being analysed.
 *
 * @param reviewAbove more attempts than this need a review
 * @param blockAbove  more attempts than this are blocked
 */
public record FraudRules(int reviewAbove, int blockAbove) {

    public FraudRules {
        if (reviewAbove < 1 || blockAbove < reviewAbove) {
            throw new DomainValidationException("the limits must satisfy 1 <= reviewAbove <= blockAbove");
        }
    }

    public FraudDecision decide(int attempts) {
        if (attempts > blockAbove) {
            return FraudDecision.BLOCKED;
        }
        return attempts > reviewAbove ? FraudDecision.REVIEW : FraudDecision.APPROVED;
    }
}
