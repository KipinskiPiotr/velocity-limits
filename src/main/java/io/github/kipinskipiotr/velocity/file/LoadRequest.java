package io.github.kipinskipiotr.velocity.file;

import com.fasterxml.jackson.annotation.JsonProperty;

record LoadRequest(
        String id,
        @JsonProperty("customer_id") String customerId,
        @JsonProperty("load_amount") String loadAmount,
        String time) {
}
