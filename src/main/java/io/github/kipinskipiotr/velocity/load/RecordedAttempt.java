package io.github.kipinskipiotr.velocity.load;

record RecordedAttempt(LoadAttempt attempt, LoadDecision decision) {

    boolean hasSamePayloadAs(LoadAttempt other) {
        return attempt.amount().compareTo(other.amount()) == 0 && attempt.time().equals(other.time());
    }
}
