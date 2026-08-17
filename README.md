# Eagle Bank API

A REST API for the Eagle Bank take-home exercise. It supports user registration and authentication, bank-account management, and deposits and withdrawals with transaction history. The implementation targets Java 25 and Spring Boot 4.1 and follows the supplied OpenAPI contract under `openapi/`.

## Prerequisites

- Java 25
- Docker (for the PostgreSQL Testcontainer and the local database example below)

The Maven Wrapper is included, so a separate Maven installation is not required.

## Test and verify

Run the complete unit and integration-test build:

```shell
./mvnw clean verify
./mvnw spotless:check
```

Integration tests start PostgreSQL 17 with Testcontainers. Docker must therefore be running.

## Run locally

Start PostgreSQL:

```shell
docker run --name eaglebank-postgres \
  -e POSTGRES_DB=eaglebank \
  -e POSTGRES_USER=eaglebank \
  -e POSTGRES_PASSWORD=eaglebank \
  -p 5432:5432 \
  postgres:17
```

Then start the application:

```shell
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/eaglebank \
SPRING_DATASOURCE_USERNAME=eaglebank \
SPRING_DATASOURCE_PASSWORD=eaglebank \
./mvnw spring-boot:run
```

Liquibase applies the schema migrations automatically. The API is available at `http://localhost:8080`; its contract is [openapi/openapi.yaml](openapi/openapi.yaml).

## Authentication flow

1. Register with `POST /v1/users`, including a password.
2. Submit the same email and password to `POST /v1/auth/login`.
3. Read the JWT from the response `token` property.
4. Send protected requests with `Authorization: Bearer <token>`.

Transaction creation also requires an `Idempotency-Key` header. Retrying the same request with the same key returns the original transaction and sets `Idempotency-Replayed: true`; reusing a key for different transaction details returns `409 Conflict`.

The JWT subject is the user ID. Passwords are BCrypt-hashed and are never returned by the API. Authentication uses JWTs signed with RSA. Signing keys are generated when the application starts, which is suitable for this exercise; production should use managed, persistent keys with rotation and secure storage.

## Technology and design choices

- Spring JDBC and `JdbcClient` were chosen for explicit SQL and simple persistence without an ORM.
- Liquibase owns incremental database migrations.
- Integration tests use Testcontainers with PostgreSQL, exercising the same database engine used at runtime.
- Monetary values use `BigDecimal` and fixed-scale PostgreSQL numeric columns.
- Deposits and withdrawals update balances with atomic SQL. Withdrawals use a conditional update so concurrent requests cannot overdraw an account.
- `TransactionService.create` is `@Transactional`, keeping the balance update and transaction insert consistent and rolling both back on failure.
- Transaction creation uses account-scoped idempotency keys, database uniqueness, and a PostgreSQL transaction-scoped advisory lock so concurrent retries apply a balance change only once.
- API failures use RFC 9457 `ProblemDetail` responses with stable application error codes for expected domain failures.
- The code is organised by feature (`user`, `auth`, `account`, and `transaction`) with controller, service, and repository boundaries.

## Assumptions and deviations

- `POST /v1/auth/login`, `LoginRequest`, `LoginResponse`, and the registration password field extend the supplied contract to make secured operations usable.
- The supplied OpenAPI `accountNumber` contract was followed where prose and specification differed: account numbers are eight digits beginning with `01`.
- Account numbers use simple generation with database-enforced uniqueness and bounded retry. Production should use a proper allocation mechanism and/or a separate internal identifier.
- Only GBP personal accounts are supported, matching the supplied enums.
- A zero-value transaction is accepted because the supplied schema permits a minimum of `0.00`; no additional business rule was invented.

## Production considerations

Before production use, externalise and rotate persistent signing keys; manage database credentials with a secrets service; configure trusted JWT issuer/audience claims; add observability, rate limiting, and audit logging; and define operational backup and migration procedures. A production money system would also need a stronger ledger model, idempotency keys, currency-specific precision rules, and a formal account-number allocation process.
