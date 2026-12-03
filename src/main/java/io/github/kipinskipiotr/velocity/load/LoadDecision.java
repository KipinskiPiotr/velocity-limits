package io.github.kipinskipiotr.velocity.load;

import io.github.kipinskipiotr.velocity.limits.DeclineReason;

/** {@code declineReason} is null for an accepted load. */
public record LoadDecision(String loadId, String customerId, boolean accepted, DeclineReason declineReason) {

    static LoadDecision accepted(LoadAttempt attempt) {
        return new LoadDecision(attempt.loadId(), attempt.customerId(), true, null);
    }

    static LoadDecision declined(LoadAttempt attempt, DeclineReason reason) {
        return new LoadDecision(attempt.loadId(), attempt.customerId(), false, reason);
    }
}
