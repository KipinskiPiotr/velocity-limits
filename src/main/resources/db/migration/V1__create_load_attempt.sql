CREATE TABLE load_attempt (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    load_id        VARCHAR(64)              NOT NULL,
    customer_id    VARCHAR(64)              NOT NULL,
    amount         NUMERIC(19, 2)           NOT NULL,
    attempted_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    accepted       BOOLEAN                  NOT NULL,
    decline_reason VARCHAR(32),
    processed_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_load_attempt_customer_load UNIQUE (customer_id, load_id),
    CONSTRAINT ck_load_attempt_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_load_attempt_decline_reason CHECK (
        (accepted = TRUE AND decline_reason IS NULL) OR
        (accepted = FALSE AND decline_reason IS NOT NULL)
    )
);

CREATE INDEX ix_load_attempt_customer_time ON load_attempt (customer_id, attempted_at);
