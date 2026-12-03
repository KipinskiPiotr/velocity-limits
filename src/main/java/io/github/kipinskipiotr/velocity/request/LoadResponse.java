package io.github.kipinskipiotr.velocity.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.kipinskipiotr.velocity.load.LoadDecision;

public record LoadResponse(String id, @JsonProperty("customer_id") String customerId, boolean accepted) {

    public static LoadResponse from(LoadDecision decision) {
        return new LoadResponse(decision.loadId(), decision.customerId(), decision.accepted());
    }
}
