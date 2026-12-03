package io.github.kipinskipiotr.velocity.file;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.kipinskipiotr.velocity.load.LoadDecision;

record LoadResponse(String id, @JsonProperty("customer_id") String customerId, boolean accepted) {

    static LoadResponse from(LoadDecision decision) {
        return new LoadResponse(decision.loadId(), decision.customerId(), decision.accepted());
    }
}
