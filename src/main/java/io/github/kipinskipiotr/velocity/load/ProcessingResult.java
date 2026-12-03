package io.github.kipinskipiotr.velocity.load;

/**
 * A duplicate carries the decision made for the first attempt with the same id, so each adapter decides how to
 * respond: the file adapter skips it, the API replays it, or rejects it when the amount or time differs.
 */
public sealed interface ProcessingResult {

    LoadDecision decision();

    record Decided(LoadDecision decision) implements ProcessingResult {
    }

    record Duplicate(LoadDecision decision) implements ProcessingResult {
    }

    record ConflictingDuplicate(LoadDecision decision) implements ProcessingResult {
    }
}
