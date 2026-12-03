-- One row per customer, locked with SELECT ... FOR UPDATE to serialize the attempts of a customer.
CREATE TABLE customer (
    id         VARCHAR(64)              PRIMARY KEY,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO customer (id)
SELECT DISTINCT customer_id FROM load_attempt;

ALTER TABLE load_attempt
    ADD CONSTRAINT fk_load_attempt_customer FOREIGN KEY (customer_id) REFERENCES customer (id);
