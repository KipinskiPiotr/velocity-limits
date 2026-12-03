# Velocity Limits

A Spring Boot application that accepts or declines attempts to load funds into customer accounts, based on per-customer velocity limits:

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

## Tests

```bash
./mvnw verify
```

- Unit tests for the time windows, the limit rules, `LoadAttempt` invariants and the input parser.
- Spring Boot tests of `FundLoadService` against the in-memory database (scenarios from the task, day and week boundaries, duplicates, per-customer limits).
- An end-to-end test that runs the application on `samples/input.txt` and compares the result with `samples/expected-output.txt` line by line.

CI (GitHub Actions) runs `./mvnw verify` on every push to `main` and every pull request.

## Design

```
input line ──> LoadRequestParser ──> LoadAttempt ──> FundLoadService ──> ProcessingResult ──> output line
               (file adapter)                         │                   (Decided | Duplicate)
                                                      ├─ LoadAttemptRepository   (JdbcClient, H2)
                                                      ├─ CustomerLimitsProvider  (limits of the customer)
                                                      └─ VelocityLimitsChecker   (VelocityRule × 3)
```

| Package | Responsibility |
|---|---|
| `file` | Input adapter: parses lines, writes one decision per line, `--input` / `--output` handling. |
| `load` | `FundLoadService`: one transaction per attempt; duplicate check, activity query, decision, persistence. |
| `limits` | Limit values and rules. Rules are pure functions, unaware of the database. |

`FundLoadService.process()` per attempt:

1. If the customer already has an attempt with the same `id`, return the first decision (`Duplicate`).
2. Get the customer's limits from `CustomerLimitsProvider`.
3. Sum the customer's **accepted** loads in the day and the week of the attempt with one query.
4. Run the rules in order (daily count, daily amount, weekly amount); the first broken one declines the load.
5. Store the attempt, accepted or declined, with the decline reason.

### Database

An in-memory H2 database in PostgreSQL compatibility mode, migrated by Flyway. One table, `load_attempt`, stores every processed attempt:

- `UNIQUE (customer_id, load_id)` backs up the duplicate check at the database level.
- `NUMERIC(19, 2)` amount with `CHECK (amount > 0)`.
- `decline_reason` is required exactly when `accepted` is false (`CHECK`).
- Index on `(customer_id, attempted_at)` serves the day and week query as a single range scan.

## Decisions and assumptions

- **Duplicates are detected per customer, by `(customer_id, id)`.** The task says a load id is repeated "for a particular user", and the sample input reuses the same `id` for different customers. Deduplicating by `id` alone would skip 15 valid loads in the sample, and 3 later decisions would change as a result.
- **The load `id` works like an idempotency key scoped to the customer.** A repeated id is ignored even if its amount or time differs, as the task requires. A different payload is logged as a warning, because it is more likely a client bug than a retry. A payments API would typically reject such a request instead (e.g. `409` / `422`).
- **Only accepted loads count towards the limits**, including the 3 loads per day limit ("loads performed"). Declined attempts are still stored for auditing and troubleshooting.
- **Reaching a limit exactly is allowed**: $5,000 in a day is accepted, $5,000.01 is not.
- **Windows are computed from the event time, not the processing time**, as half-open ranges `[start, end)` in UTC. The input is assumed to be in chronological order, as the task states.
- **Amounts are `BigDecimal`**, compared with `compareTo`. Only USD is supported, so amounts with more than 2 decimal places are rejected. `long` cents would also work, but currencies differ in minor units (JPY 0, BHD 3), so a decimal with an explicit currency is the more general model.
- **Limits come from configuration** (`velocity.limits.*`, validated at startup) through `CustomerLimitsProvider.limitsFor(customerId)`. Real limits would depend on the customer's plan, which this service does not own; the interface is where a lookup in the account service would plug in.
- **Plain SQL through `JdbcClient` instead of JPA.** The core query is an aggregation over a time range, which reads best as SQL, and there are no relationships or object graphs that an ORM would help with.
- **Invalid input lines are logged and skipped** (no output line), and processing continues. Any other failure, e.g. a database error, stops processing, because every later decision depends on the state left by earlier ones. This approach was confirmed with the hiring team.
- **When several limits are broken, the first rule in order is stored** as the decline reason.

## Error handling and logging

- An invalid line (malformed JSON, missing field, id longer than 64 characters, amount not like `$123.45` or not positive, invalid timestamp) produces a `WARN` with the line number and the reason.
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

- **Concurrency.** The check-then-insert in `FundLoadService` is safe for the sequential file input, but two concurrent requests for the same customer could both pass the limits. A per-customer row lock (`SELECT ... FOR UPDATE` on a customer row) inside the existing transaction would serialize them without blocking other customers. The lock belongs in the service, so every input adapter gets it.
- **Real-time API.** A `POST /loads` endpoint (or a Kafka consumer partitioned by `customer_id`, which also keeps per-customer ordering) would be another thin adapter on top of `FundLoadService`.
- **Persistent database.** PostgreSQL instead of H2 (the SQL already runs in PostgreSQL mode), with Testcontainers in tests.
- **Limits per plan** from the account service, cached, behind `CustomerLimitsProvider`.
- **Multiple currencies**: a currency column, scale from `Currency.getDefaultFractionDigits()` and limits per currency.
- **Out-of-order events**: decisions already made are not revisited; ordering would have to be guaranteed per customer upstream.
- **Observability**: metrics for accepted, declined (by reason) and invalid loads, and structured JSON logs.
- **Data protection**: customer ids and amounts in logs may need masking depending on the compliance requirements.

## AI usage

Built with Claude Code as a pair programmer; I made the design decisions and reviewed every change.
