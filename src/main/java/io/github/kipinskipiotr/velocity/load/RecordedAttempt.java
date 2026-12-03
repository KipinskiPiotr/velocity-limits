package io.github.kipinskipiotr.velocity.load;

record RecordedAttempt(LoadAttempt attempt, LoadDecision decision) {

    boolean hasSamePayloadAs(LoadAttempt other) {
        return attempt.amount().equals(other.amount()) && attempt.time().equals(other.time());
    }
}
