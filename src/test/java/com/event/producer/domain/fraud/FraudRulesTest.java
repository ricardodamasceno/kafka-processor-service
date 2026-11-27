package com.event.producer.domain.fraud;

import com.event.producer.domain.shared.DomainValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FraudRulesTest {

    private final FraudRules rules = new FraudRules(3, 5);

    @Test
    void theDecisionFollowsTheLimits() {
        assertEquals(FraudDecision.APPROVED, rules.decide(1));
        assertEquals(FraudDecision.APPROVED, rules.decide(3));
        assertEquals(FraudDecision.REVIEW, rules.decide(4));
        assertEquals(FraudDecision.REVIEW, rules.decide(5));
        assertEquals(FraudDecision.BLOCKED, rules.decide(6));
    }

    @Test
    void limitsThatMakeNoSenseAreRefused() {
        assertThrows(DomainValidationException.class, () -> new FraudRules(0, 5));
        assertThrows(DomainValidationException.class, () -> new FraudRules(5, 3));
    }
}
