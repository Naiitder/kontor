# Kontor

[![CI](https://github.com/naiitder/kontor/actions/workflows/ci.yml/badge.svg)](https://github.com/naiitder/kontor/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot 4](https://img.shields.io/badge/Spring%20Boot-4-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)

**Kontor** is a double-entry banking transaction system built with Spring Boot and PostgreSQL.
It focuses on the hard parts of moving money correctly: a ledger that always balances,
transfers that are never lost or duplicated under concurrency, and safe retries.

> *Kontor* is the German word for a merchant's counting house, the room where the books were kept.

---

## Highlights

- **Double-entry ledger.** Every operation is a journal entry whose debits equal its credits. The ledger is append-only, enforced by PostgreSQL triggers.
- **No lost updates.** Concurrent deposits and transfers on the same account are serialized with pessimistic row locks (`SELECT ... FOR UPDATE`).
- **No deadlocks.** Accounts are always locked in a global, deterministic order.
- **No duplicate transfers.** An `Idempotency-Key` header makes transfers safe to retry: the same request never moves money twice, even when retries arrive at the same time.
- **Reconciliation built in.** An analytics endpoint recomputes every balance from the ledger and reports any account whose cached balance has drifted.
- **Tested against real PostgreSQL.** 144 test executions, including concurrency tests with up to 40 parallel threads, run against PostgreSQL 17 in Testcontainers locally and in CI.
- **Production-style API.** OpenAPI documentation with Swagger UI, RFC 9457 problem details for every error, a multi-stage Docker image running as a non-root user, and a GitHub Actions pipeline.

## Tech stack

| Area | Technology |
|---|---|
| Language / runtime | Java 21 (Eclipse Temurin) |
| Framework | Spring Boot 4 (Web MVC, Data JPA, Validation, Actuator) |
| Database | PostgreSQL 17, Flyway migrations |
| Data access | Spring Data JPA (writes) and `JdbcClient` (analytics) |
| API docs | springdoc-openapi, Swagger UI |
| Testing | JUnit 5, AssertJ, MockMvc, Testcontainers |
| Delivery | Docker (multi-stage), Docker Compose, GitHub Actions, Dependabot |

---

## Quick start

The only requirement is Docker.

```bash
git clone https://github.com/naiitder/kontor.git
cd kontor
docker compose --profile app up --build
```

Then open **http://localhost:8080/swagger-ui.html** to explore and try the API.

<details>
<summary><strong>Try it from the terminal</strong></summary>

```bash
# Open two accounts
ANA=$(curl -s -X POST localhost:8080/api/v1/accounts -H "Content-Type: application/json" \
  -d '{"name": "Ana", "currency": "CHF"}' | jq -r .id)
BEN=$(curl -s -X POST localhost:8080/api/v1/accounts -H "Content-Type: application/json" \
  -d '{"name": "Ben", "currency": "CHF"}' | jq -r .id)

# Deposit 500.00 CHF into Ana's account (amounts are in minor units)
curl -s -X POST localhost:8080/api/v1/accounts/$ANA/deposits -H "Content-Type: application/json" \
  -d '{"amountMinor": 50000}' | jq

# Transfer 100.00 CHF to Ben. Run this twice: the second call is a replay (200 + Idempotent-Replayed)
KEY=$(uuidgen)
curl -i -X POST localhost:8080/api/v1/transfers -H "Content-Type: application/json" \
  -H "Idempotency-Key: $KEY" \
  -d "{\"fromAccountId\": \"$ANA\", \"toAccountId\": \"$BEN\", \"amountMinor\": 10000}"

# Statement and ledger health
curl -s localhost:8080/api/v1/accounts/$ANA/statement | jq
curl -s localhost:8080/api/v1/analytics/overview | jq
```
</details>

---

## How the ledger works

Books are kept from the **bank's point of view**:

- A **customer account** is a liability of the bank (money the bank owes): its balance grows with **credits**.
- The **cash account** is an asset (money the bank holds): its balance grows with **debits**.

| Operation | Debit | Credit |
|---|---|---|
| Ana deposits 500 CHF | Cash 500 | Ana 500 |
| Ana transfers 100 CHF to Ben | Ana 100 | Ben 100 |
| Ben withdraws 30 CHF | Ben 30 | Cash 30 |
| **Totals** | **630** | **630** |

Final balances: Cash 470, Ana 400, Ben 70. Note that **400 + 70 = 470**: the bank owes its customers exactly what it holds in cash. The analytics endpoint checks this invariant across the whole bank.

A journal entry can only be created through `JournalEntry.post(...)`, which rejects unbalanced entries, non-positive amounts and mixed currencies. `Account.apply(...)` is package-private, so no code outside the ledger package can change a balance without a balanced entry.

---

## Architecture

```mermaid
flowchart LR
    client["Client / Swagger UI"] -->|"HTTP + JSON"| api

    subgraph core["Kontor Core (Spring Boot)"]
        api["REST controllers<br/>account · transfer · analytics"]
        services["Application services<br/>@Transactional"]
        domain["Domain model<br/>Account · JournalEntry · Posting"]
        jpa["Spring Data JPA<br/>pessimistic locks"]
        jdbc["JdbcClient<br/>SQL aggregations"]
        errors["GlobalExceptionHandler<br/>RFC 9457"]

        api --> services
        services --> domain
        services --> jpa
        services --> jdbc
        api -.-> errors
    end

    jpa --> db[("PostgreSQL 17<br/>Flyway · constraints · triggers")]
    jdbc --> db
```

The code is organized **by feature**, not by layer:

```
backend/src/main/java/io/github/naiitder/kontor/
├── ledger/      # Domain core: accounts, journal entries, postings, repositories
├── account/     # Open accounts, cash deposits/withdrawals, statements, IBAN generation
├── transfer/    # Idempotent transfers between customer accounts
├── analytics/   # Read-side SQL: KPIs, volume series, top accounts, reconciliation
└── web/         # Cross-cutting: error handling, OpenAPI configuration
```

---

## Design decisions

### Money as integers in minor units
Amounts are stored as `BIGINT` in minor units (`1250` = 12.50 CHF) and handled as `long` with overflow-checked arithmetic (`Math.addExact`). This avoids floating-point rounding and formatting ambiguity. The API uses the same convention, as payment APIs such as Stripe do.

### Append-only ledger, enforced by the database
Journal entries, postings and transfers can never be updated or deleted: a PostgreSQL trigger rejects any `UPDATE` or `DELETE`, and the JPA entities are `@Immutable`. Mistakes are corrected with new entries, never by editing history. A `CHECK` constraint also prevents a customer balance from going negative, as a last line of defense if the application had a bug.

### Cached balances, verified by reconciliation
Each account stores its current balance so that checks and locks don't need to sum the whole history. The postings remain the source of truth: `GET /api/v1/analytics/overview` recomputes every balance from the ledger and reports `accountsOutOfSync`.

### Pessimistic locking for concurrent updates
Without locking, two concurrent deposits can both read the same balance and one of them is silently lost (a *lost update*). Accounts are read with `SELECT ... FOR UPDATE` before their balance changes, so the second transaction waits for the first one to commit. Pessimistic locking was chosen over optimistic locking because contention on the same accounts is expected and retries would add complexity to every money movement.

### Global lock ordering to prevent deadlocks
A transfer locks two accounts. If A→B and B→A ran at the same time, each could hold one lock and wait for the other forever. Kontor follows one rule everywhere:

> **Customer accounts are locked in ascending id order; the cash account is always locked last.**

### Idempotent transfers
Clients send an `Idempotency-Key` header with every transfer. The key is checked **after** the account locks are acquired:

```mermaid
sequenceDiagram
    participant R1 as Request 1
    participant R2 as Request 2 (same key)
    participant DB as PostgreSQL

    R1->>DB: lock accounts (FOR UPDATE)
    R2->>DB: lock accounts (waits)
    R1->>DB: key exists? no
    R1->>DB: insert journal entry + transfer, COMMIT
    DB-->>R2: locks acquired
    R2->>DB: key exists? yes
    R2-->>R2: return original transfer (200, Idempotent-Replayed)
```

Because duplicates on the same accounts are serialized by the locks, a retry sees the committed result instead of executing again. A `UNIQUE` constraint on the key is the final guarantee for any case the locks don't cover. Reusing a key with a different request returns `422`.

### JPA for writes, SQL for reads
Writes go through rich JPA entities that protect the business rules. Analytics queries (aggregations with `GROUP BY` and `date_trunc`) use `JdbcClient` with parameterized SQL, a lightweight form of CQRS. Daily buckets are computed in the `Europe/Zurich` time zone, because a Swiss banking day starts at midnight in Zurich, not in UTC.

### Errors as RFC 9457 problem details
Every error, from domain errors to Spring's own (malformed JSON, missing header, invalid UUID), returns `application/problem+json` with a stable `type`. Business rule violations return `422`, missing resources `404`, and concurrency conflicts `409`. Unexpected errors return a generic `500` while the details go to the logs only, so database internals are never exposed.

### Testing against the real database
Integration tests run against PostgreSQL 17 in Testcontainers rather than an in-memory database, because the system relies on PostgreSQL-specific behavior: PL/pgSQL triggers, row locks and `date_trunc ... AT TIME ZONE`. All integration test classes share one Spring context and one container.

---

## API overview

Full interactive documentation is available at `/swagger-ui.html`, and the OpenAPI contract at `/v3/api-docs`.

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/v1/accounts` | Open a customer account (generates a valid Swiss IBAN) |
| `GET` | `/api/v1/accounts/{id}` | Get an account |
| `POST` | `/api/v1/accounts/{id}/deposits` | Deposit cash |
| `POST` | `/api/v1/accounts/{id}/withdrawals` | Withdraw cash |
| `GET` | `/api/v1/accounts/{id}/statement` | Paginated statement with date filters |
| `POST` | `/api/v1/transfers` | Create a transfer (requires `Idempotency-Key`) |
| `GET` | `/api/v1/transfers/{id}` | Get a transfer |
| `GET` | `/api/v1/analytics/overview` | KPIs and ledger health |
| `GET` | `/api/v1/analytics/volume` | Operation volume by day or month |
| `GET` | `/api/v1/analytics/top-accounts` | Accounts with the highest volume |

---

## Development

Requirements: Java 21 and Docker.

```bash
# Start only PostgreSQL
docker compose up -d

# Run the application
cd backend
./mvnw spring-boot:run

# Run all tests (starts its own PostgreSQL in Testcontainers)
./mvnw verify
```

### Tests

| Type | What it covers |
|---|---|
| Unit | Double-entry rules, Swiss IBAN generation and validation (mod-97) |
| Integration | Services and repositories against PostgreSQL: deposits, withdrawals, statements, transfers, analytics |
| Concurrency | 20 simultaneous deposits, 40 opposing transfers, 10 simultaneous retries with the same idempotency key |
| Web | HTTP status codes and problem details for every error path, OpenAPI contract |

The concurrency tests were written **before** the fixes: the lost-update test failed until pessimistic locking was added, and the opposing-transfers test failed with `deadlock detected` until lock ordering was introduced.

---

## Known limitations and next steps

- **No authentication yet.** Analytics endpoints expose bank-wide data and should be restricted to an admin role. The idempotency key should become unique per client.
- **Single cash account (CHF).** Every deposit and withdrawal locks the same row, a known *hot account* bottleneck in ledger systems. Real systems shard the cash account or batch its updates.
- **Failed transfers are not stored.** A retry after a failure (for example, insufficient funds) is executed again.
- **Development defaults.** Credentials in `docker-compose.yml` are for local use only, and Swagger UI would be disabled or protected in production.
- **Frontend.** *Kontor Insights*, a React + TypeScript dashboard built on the analytics endpoints, is the next part of this project.

---

## License

[MIT](LICENSE)

## Author

**Raúl Junquera** · [GitHub](https://github.com/naiitder) · [LinkedIn](https://www.linkedin.com/in/raul-junquera-abellan/)