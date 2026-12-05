# Velocity Limits

A Spring Boot application that accepts or declines attempts to load funds into customer accounts, from a file or over a REST API, based on per-customer velocity limits:

- at most **$5,000** loaded per day,
- at most **$20,000** loaded per week,
- at most **3 loads** per day, regardless of amount.

Days end at midnight UTC and weeks start on Monday 00:00 UTC.

## Running

Requires Java 25.

```bash
./mvnw -q package -DskipTests

# decisions to stdout
java -jar target/velocity-limits-1.0.0.jar --input=samples/input.txt

# decisions to a file
java -jar target/velocity-limits-1.0.0.jar --input=samples/input.txt --output=output.txt
```

With `--input` the application starts without a web server, processes the file and exits (exit code 1 if it fails, e.g. the input file does not exist). Logs go to stderr, so stdout contains only the decisions and can be redirected.

The output for the sample input matches the expected output from the task:

```bash
java -jar target/velocity-limits-1.0.0.jar --input=samples/input.txt > output.txt
diff <(tr -d '\r' < samples/expected-output.txt) output.txt && echo identical
```

### REST API

Without `--input` the application runs as a web service on port 8080 (in-memory database, so the state is lost on restart):

```bash
java -jar target/velocity-limits-1.0.0.jar

curl -i localhost:8080/api/v1/loads -H 'Content-Type: application/json' \
  -d '{"id":"15887","customer_id":"528","load_amount":"$3318.47","time":"2000-01-01T00:00:00Z"}'
```

| Case | Response |
|---|---|
| Accepted or declined | `200` with `{"id":"15887","customer_id":"528","accepted":true}` |
| Duplicate `id` of the customer, same amount and time | `200` with the first decision and header `Idempotent-Replayed: true` |
| Duplicate `id` of the customer, different amount or time | `422` problem detail |
| Invalid field | `400` problem detail (`application/problem+json`), `detail` has the same message as the file log |
| Body that is not a JSON load request | `400` problem detail saying which fields are expected |

A decline is a `200`, not an error: the request was valid and processed, and `accepted: false` is the result. A retry with the same payload gets the first decision again, so a client retrying after a timeout gets the same answer. A different payload under a used `id` gets a `422`, so the client learns that its request was not processed.

## Tests

```bash
./mvnw verify
```

- Unit tests for `Money`, the time windows, the limit rules, `LoadAttempt` and `VelocityLimits` invariants and the input parser.
- Spring Boot tests of `FundLoadService` against the in-memory database (scenarios from the task, day and week boundaries, duplicates, per-customer limits).
- Concurrency tests: 10 parallel attempts of one customer accept at most 3 loads, and 10 parallel duplicates are decided once.
- MockMvc tests of the REST endpoint: decisions, duplicate replay, duplicate with a different payload, invalid requests.
- An end-to-end test that runs the application on `samples/input.txt` and compares the result with `samples/expected-output.txt` line by line.

CI (GitHub Actions) runs `./mvnw verify` on every push to `main` and every pull request.

## Design

```
input line   ──┐                                                                                   ┌─> output line
               ├─> LoadRequestParser ──> LoadAttempt ──> FundLoadService ──> ProcessingResult ─────┤
POST request ──┘                                         │                                         └─> HTTP response
                                                         ├─ LoadAttemptRepository   (JdbcClient, H2, row lock)
                                                         ├─ CustomerLimitsProvider  (limits of the customer)
                                                         └─ VelocityLimitsChecker   (VelocityRule × 3)
```

| Package | Responsibility |
|---|---|
| `file` | File adapter: reads lines, writes one decision per line, `--input` / `--output` handling. |
| `api` | REST adapter: `POST /api/v1/loads`, duplicate replay, `400` / `422` problem details. |
| `request` | Request format shared by both adapters: JSON fields, validation of `id`, amount and time, response. |
| `load` | `FundLoadService`: one transaction per attempt; customer lock, duplicate check, activity query, decision, persistence. |
| `limits` | Limit values and rules. Rules are pure functions, unaware of the database. |
| `money` | `Money` value object used for every amount. |
| `config` | H2 TCP server for inspecting the database, `local` profile only. |

`FundLoadService.process()` per attempt:

1. Create the customer row if missing and lock it (`SELECT ... FOR UPDATE`), so attempts of one customer run one at a time.
2. If the customer already has an attempt with the same `id`, return the first decision (`Duplicate`, or `ConflictingDuplicate` when the amount or time differs).
3. Get the customer's limits from `CustomerLimitsProvider`.
4. Sum the customer's **accepted** loads in the day and the week of the attempt with one query.
5. Run the rules in order (daily count, daily amount, weekly amount); the first broken one declines the load.
6. Store the attempt, accepted or declined, with the decline reason.

### Database

An in-memory H2 database in PostgreSQL compatibility mode, migrated by Flyway (`src/main/resources/db/migration`). Resulting schema (constraint names omitted):

```sql
-- One row per customer, locked with SELECT ... FOR UPDATE to serialize the attempts of a customer.
CREATE TABLE customer (
    id         VARCHAR(64)              PRIMARY KEY,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Every processed attempt, accepted or declined.
CREATE TABLE load_attempt (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    load_id        VARCHAR(64)              NOT NULL,
    customer_id    VARCHAR(64)              NOT NULL REFERENCES customer (id),
    amount         NUMERIC(19, 2)           NOT NULL CHECK (amount > 0),
    attempted_at   TIMESTAMP WITH TIME ZONE NOT NULL,  -- event time from the input line or request, used for the windows
    accepted       BOOLEAN                  NOT NULL,
    decline_reason VARCHAR(32),                        -- set exactly when accepted is false (CHECK)
    processed_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (customer_id, load_id)                      -- backs up the duplicate check
);

-- Finds the attempts of a customer in the day and week range without scanning the table.
CREATE INDEX ix_load_attempt_customer_time ON load_attempt (customer_id, attempted_at);
```

## Decisions and assumptions

### Business rules

- **Duplicates are detected per customer, by `(customer_id, id)`.** The task says a load id is repeated "for a particular user", and the sample input reuses the same `id` for different customers. Deduplicating by `id` alone would skip 15 valid loads in the sample, and 3 later decisions would change as a result.
- **A repeated `id` is ignored even if its amount or time differs**, as the task requires. A different payload is logged as a warning, because it is more likely a client bug than a retry.
- **Only accepted loads count towards the limits**, including the 3 loads per day limit ("loads performed"). Declined attempts are still stored for auditing and troubleshooting.
- **Reaching a limit exactly is allowed**: $5,000 in a day is accepted, $5,000.01 is not.
- **Windows are computed from the event time, not the processing time**, as half-open ranges `[start, end)` in UTC. Times with an offset (`+02:00`) are converted to UTC. The input is assumed to be in chronological order, as the task states.
- **When several limits are broken, the first rule in order is stored** as the decline reason.

### Technical decisions

- **Attempts of one customer are serialized with a row lock.** Without it, two concurrent requests could both read the same activity and both pass a limit, or both insert the same `id`. Locking a `customer` row (instead of e.g. a Java lock) also works across several instances of the service, and attempts of different customers do not wait for each other. The lock is in the service, so every adapter gets it.
- **Every amount is a `Money` value object**: load amounts, limits and sums of accepted loads. It wraps a `BigDecimal` kept at a scale of 2, so `5000`, `5000.0` and `5000.00` are equal (`BigDecimal.equals` would say they are not), and fractions of cents are rejected in one place. `long` cents would also work, but currencies differ in minor units (JPY 0, BHD 3), so a decimal that can carry its currency is the more general model.
- **`Money` has no currency yet**, because the input, the database and the limits are USD only (see Production considerations).
- **Limits come from configuration** (`velocity.limits.*`, bound directly to `VelocityLimits`, which rejects missing or non-positive limits, so a wrong value stops the application at startup) through `CustomerLimitsProvider.limitsFor(customerId)`. Real limits would depend on the customer's plan, which this service does not own; the interface is where a lookup in the account service would plug in.
- **Plain SQL through `JdbcClient` instead of JPA.** The core query is an aggregation over a time range, which reads best as SQL, and there are no relationships or object graphs that an ORM would help with.

## Error handling and logging

- An invalid line (malformed JSON, missing field, id longer than 64 characters, amount not like `$123.45` or not positive, invalid timestamp) produces a `WARN` with the line number and the reason, is skipped (no output line), and processing continues. This approach was confirmed with the hiring team.
- An invalid line is never stored, so it does not take up its `id`: a later valid line with the same `id` is processed as the first one.
- Any other failure, e.g. a database error, stops processing, because every later decision depends on the state left by earlier ones.
- The API rejects the same invalid requests with a `400` problem detail and logs them as `WARN`, including a body that cannot be read as JSON (with the parser's reason).
- Every log line written while processing a line carries its number (`[line=42]`), including logs from the service.
- Declined loads are logged at `INFO` with the reason, the amount and the customer's current activity; accepted loads at `DEBUG`.
- A summary is logged at the end: accepted, declined, duplicates and invalid lines.

## Development and troubleshooting

Run the application with the `local` profile to inspect the in-memory database from an IDE while it runs:

```bash
java -jar target/velocity-limits-1.0.0.jar --spring.profiles.active=local
```

Then connect an H2 data source to `jdbc:h2:tcp://localhost:9092/mem:velocity` (user `sa`, empty password). The port can be changed with `--h2.tcp-port`. The TCP server is started only in the `local` profile.

Example: why were a customer's loads declined?

```sql
SELECT load_id, amount, attempted_at, accepted, decline_reason
FROM load_attempt
WHERE customer_id = '528'
ORDER BY attempted_at;
```

## Production considerations

What I would add before running this as a real service:

- **Event time from the client.** Windows use the `time` sent in the request, which is right for the file, but an API client could send a past or future time to land in an empty window and get around the limits. A real-time API would use the server's time, or reject times too far from it.
- **Lock waits.** A transaction waiting for the customer lock holds a pooled connection, so a burst of requests of one customer could use up the pool and delay other customers. H2 gives up after its default lock timeout of about 2 seconds (the API then answers `500`); PostgreSQL waits indefinitely by default. Ways to bound it, which can be combined:
  - a short `lock_timeout` on PostgreSQL, answering `503` / `429` when it expires instead of waiting;
  - rate limiting per customer at the API gateway, which also stops one client from flooding the service;
  - a queue partitioned by `customer_id` (Kafka, below), where one consumer handles a customer's loads in order, so there is nothing to wait for.
- **Kafka consumer** partitioned by `customer_id`, which also keeps per-customer ordering, as another thin adapter on top of `FundLoadService`.
- **API security**: authentication, and checking that the caller may load funds for the given customer.
- **Persistent database.** PostgreSQL instead of H2 (the SQL already runs in PostgreSQL mode), with Testcontainers in tests.
- **Limits per plan** from the account service, cached, behind `CustomerLimitsProvider`.
- **Multiple currencies**: `Currency` in `Money` (scale from `Currency.getDefaultFractionDigits()`, `plus` and comparisons rejecting different currencies), a currency column and limits per currency. Exchange rates would be needed only if a load in one currency had to count towards a limit in another.
- **Out-of-order events**: decisions already made are not revisited; ordering would have to be guaranteed per customer upstream.
- **Observability**: metrics for accepted, declined (by reason) and invalid loads, and structured JSON logs.
- **Data protection**: customer ids and amounts in logs may need masking depending on the compliance requirements.

## AI usage

Built with Claude Code as a pair programmer; I made the design decisions and reviewed every change.
