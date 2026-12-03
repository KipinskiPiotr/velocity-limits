package io.github.kipinskipiotr.velocity.request;

import com.fasterxml.jackson.annotation.JsonProperty;

public record LoadRequest(
        String id,
        @JsonProperty("customer_id") String customerId,
        @JsonProperty("load_amount") String loadAmount,
        String time) {
}
