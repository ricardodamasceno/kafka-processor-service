package com.event.producer.domain.fraud;

/** What the analysis says about a purchase attempt. */
public enum FraudDecision {
    APPROVED,
    /** Not clear enough to approve or to block: someone has to look at it. */
    REVIEW,
    BLOCKED
}
