# gmail app password
# ipby bpvp itnw fomk

# smtp connectivity
# Test-NetConnection smtp.gmail.com -Port 587

# Multi-Threaded Banking Transaction Processing System

A full-stack banking transaction processing application built with Java, Spring Boot, PostgreSQL, and React. It demonstrates secure account management, concurrent transaction processing, transaction consistency, idempotency, audit logging, and performance benchmarking.

## Features

- User registration and JWT-based authentication.
- Customer profile and bank account creation.
- Savings and current account support.
- Deposit, withdrawal, and account-to-account transfer.
- Account ownership validation and recipient lookup.
- Paginated transaction history with transaction type and status filters.
- Role-based admin dashboard and statistics.
- Bounded multithreaded transaction processing.
- Database transaction management and account-level locking.
- Idempotency keys to prevent duplicate financial processing.
- Transaction audit records and failed transaction tracking.
- Structured application logging.
- SQL reports and query execution plan analysis.
- Automated tests and a 50,000-transaction performance benchmark.

## Technology Stack

### Backend
- Java 27
- Spring Boot 4.2.0
- Spring MVC
- Spring JDBC / JdbcTemplate
- Spring Security
- JWT (JJWT 0.12.6)
- BCrypt password hashing
- Maven

### Database
- PostgreSQL
- HikariCP connection pooling

### Frontend
- React 18
- Vite
- React Router
- Axios
- Recharts
- Lucide React

## Architecture Overview

The application follows a layered backend architecture:

- **Controllers:** REST API endpoints for authentication, accounts, transactions, and administration.
- **Services:** Business logic for authentication, account management, transaction execution, history, and auditing.
- **Repositories:** Database access using JDBC.
- **Models:** Entities, request objects, and response objects.
- **Security:** JWT authentication, password hashing, and role-based authorization.
- **Frontend:** React-based user and admin interfaces.

Transaction processing uses a bounded thread pool backed by a fixed-size `ThreadPoolExecutor` and an `ArrayBlockingQueue`. Database transactions and account locking protect balance updates from concurrent modification.

Transfers lock accounts in a deterministic account-ID order to reduce deadlock risk.

## Project Structure

```text
banking-transaction-system/
├── database/
│   ├── schema.sql
│   ├── seed.sql
│   ├── reports.sql
│   └── explain.sql
├── docs/
│   └── performance-analysis.md
├── frontend/
│   ├── src/
│   │   ├── api/
│   │   ├── components/
│   │   └── pages/
│   ├── .env.example
│   └── package.json
├── src/
│   ├── main/
│   │   ├── java/com/banking/
│   │   └── resources/
│   └── test/
├── .gitignore
└── pom.xml
```

## Prerequisites

Install the following before running the application:

- Java 27 JDK
- Maven
- PostgreSQL
- Node.js and npm

The commands below use Windows PowerShell.

## Database Setup

1. Start PostgreSQL.
2. Create the database:

```sql
CREATE DATABASE banking_transaction_db;
```

3. From the project root, apply the schema:

```powershell
psql -U postgres -d banking_transaction_db -f database/schema.sql
```

The schema script creates the application's tables, constraints, and indexes.

**Important:** `database/schema.sql` is intended for a fresh database. Do not execute it against an existing database containing application data.

### Sample Data

`database/seed.sql` contains sample records for a fresh database.

The seed script includes a placeholder BCrypt password hash:

`REPLACE_WITH_BCRYPT_HASH`

Replace this placeholder with a valid BCrypt hash before using the seeded account for login. Review the script before running it. Do not execute it against a database that already contains application data.

## Backend Configuration

The backend reads database and JWT secrets from environment variables.

The relevant configuration is in `src/main/resources/application.properties`.

Required variables:

- `DB_PASSWORD`: PostgreSQL password.
- `JWT_SECRET`: Base64-encoded JWT signing secret.

In PowerShell, set these variables in the terminal used to run the backend:

```powershell
$env:DB_PASSWORD = "YOUR_POSTGRES_PASSWORD"
$env:JWT_SECRET = [Convert]::ToBase64String(
    [Security.Cryptography.RandomNumberGenerator]::GetBytes(64)
)
```

Use your own PostgreSQL password. Generate a fresh JWT secret for your environment and keep it private. The generated JWT secret must remain the same while the application is running and across restarts if existing tokens are expected to remain valid.

Do not commit passwords, JWT secrets, or other credentials to version control.

### Run the Backend

From the project root:

```powershell
mvn clean test
```

Start the application:

```powershell
mvn spring-boot:run
```

The backend runs at:

`http://localhost:8080`

Keep the environment variables set in the terminal where the backend is started.

## Frontend Setup

Open a separate terminal:

```powershell
cd frontend
Copy-Item .env.example .env
npm install
npm run dev
```

The frontend environment file contains:

```properties
VITE_API_BASE_URL=http://localhost:8080
```

The frontend runs using Vite, normally at:

`http://localhost:5173`

The API client automatically attaches the stored JWT using the `Authorization: Bearer <token>` header.

## REST API Reference

All endpoints use the `/api` prefix.

### Authentication

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/auth/register` | Public |
| POST | `/api/auth/login` | Public |

Registration request:

```json
{
  "username": "example_user",
  "email": "user@example.com",
  "password": "YourPassword123",
  "fullName": "Example User",
  "phone": "9876543210",
  "address": "Example Address"
}
```

Login request:

```json
{
  "username": "example_user",
  "password": "YourPassword123"
}
```

A successful login returns the user ID, username, role, and JWT token.

### Account Management

All account endpoints require authentication.

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/accounts/create` | Create an account |
| GET | `/api/accounts/my-accounts` | Get the authenticated user's accounts |
| POST | `/api/accounts/recipient-lookup` | Look up a transfer recipient by phone |

Create account request:

```json
{
  "accountType": "SAVINGS"
}
```

Supported account types are `SAVINGS` and `CURRENT`.

Recipient lookup request:

```json
{
  "phone": "9876543210"
}
```

### Transactions

All transaction endpoints require authentication.

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/transactions/deposit` | Deposit money |
| POST | `/api/transactions/withdraw` | Withdraw money |
| POST | `/api/transactions/transfer` | Transfer money |
| GET | `/api/transactions/history` | Retrieve transaction history |

Deposit request:

```json
{
  "accountId": 1,
  "amount": 500.00,
  "idempotencyKey": "deposit-request-001"
}
```

Withdrawal request:

```json
{
  "accountId": 1,
  "amount": 200.00,
  "idempotencyKey": "withdraw-request-001"
}
```

Transfer request:

```json
{
  "fromAccountId": 1,
  "toAccountId": 2,
  "amount": 100.00,
  "idempotencyKey": "transfer-request-001",
  "confirmationPassword": "YourPassword123"
}
```

Use a unique idempotency key for each new transaction request. Reusing a key prevents the same transaction from being financially processed twice.

The authenticated user ID is derived from the JWT. Clients do not need to provide a `userId` field.

Transaction history example:

```text
GET /api/transactions/history?accountId=1&page=0&size=10
```

Optional filters:

- `transactionType`
- `status`

The history endpoint validates that the requested account belongs to the authenticated user.

### Admin APIs

These endpoints require the `ADMIN` role.

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/admin/accounts` | View all accounts |
| GET | `/api/admin/customers` | View all customers |
| GET | `/api/admin/failed-transactions` | View failed transactions |
| GET | `/api/admin/transactions` | View all transactions |
| GET | `/api/admin/audit-logs` | View transaction audit records |
| GET | `/api/admin/statistics` | View dashboard statistics |

The statistics endpoint provides customer, account, and transaction counts, successful and failed transaction counts, and total account balance.

### Authentication Header

For protected endpoints, send:

```text
Authorization: Bearer <JWT_TOKEN>
```

Registration and login are public. All other APIs require authentication, and `/api/admin/**` additionally requires the `ADMIN` role.

## Concurrency and Transaction Integrity

The transaction processing implementation includes:

- A bounded thread pool with configurable worker count and queue capacity.
- Database transaction boundaries for transaction execution.
- Account row locking to protect concurrent balance updates.
- Consistent account locking order during transfers.
- Balance validation to prevent overdrafts.
- Idempotency key handling and database uniqueness constraints.
- Separate failure processing and transaction audit records.

Default configuration:

```properties
banking.transaction-pool.size=10
banking.transaction-pool.queue-capacity=1000
```

These values can be overridden through application configuration or JVM system properties.

## Database Scripts

The `database/` directory contains:

| File | Description |
|---|---|
| `schema.sql` | Database tables, keys, constraints, and indexes |
| `seed.sql` | Sample data for a fresh database |
| `reports.sql` | Five analytical SQL reports |
| `explain.sql` | EXPLAIN ANALYZE queries for important database operations |

The analytical reports cover:

1. Top 10 accounts by transaction volume.
2. Failed transactions grouped by reason.
3. Daily transaction amounts by transaction type.
4. Accounts with more than a specified number of transactions.
5. Complete transaction history for a customer.

The execution-plan script uses `EXPLAIN (ANALYZE, BUFFERS)` to inspect query execution.

## Logging

The application uses SLF4J with Logback.

The configured log file is:

```text
logs/banking-transaction-system.log
```

Transaction logs include relevant details such as:

- Timestamp and log level.
- Transaction ID when available.
- Account ID.
- Operation and result.
- Processing thread.
- Execution duration.
- Failure category when applicable.

Sensitive credentials and passwords should not be logged. Log files are excluded from Git.

## Automated Testing

Run the backend test suite:

```powershell
mvn test
```

The tests cover transaction services, validation, execution, and concurrent processing.

The project also includes a database-backed load benchmark that submits 50,000 deposit transactions and checks transaction records, audit records, and final account balances.

## Performance Benchmark

The benchmark processes 50,000 real database-backed transactions using different worker-thread configurations.

| Worker threads | Execution time | Throughput |
|---:|---:|---:|
| 1 | 125.71 seconds | 397.74 TPS |
| 5 | 42.73 seconds | 1,170.18 TPS |
| 10 | 46.13 seconds | 1,083.84 TPS |
| 20 | 60.82 seconds | 822.12 TPS |

All four recorded runs completed with:

- 50,000 submitted transactions.
- 50,000 successful transactions.
- 0 failed transactions.
- 50,000 database transaction records.
- 50,000 successful transaction records.
- 50,000 audit records.
- Verified final balances across 10 benchmark accounts.

Five worker threads produced the highest throughput in these measurements. Increasing the worker count beyond five did not improve performance in this test environment.

These results are environment-specific measurements, not production capacity guarantees. The benchmark uses a deposit-only workload over ten accounts, and each worker configuration was measured once. See [`docs/performance-analysis.md`](docs/performance-analysis.md) for methodology, observations, and limitations.

## Important Notes

- This is an educational banking transaction processing project, not a production banking platform.
- Transactions are simulated within the application; no real bank, ATM, or payment network is integrated.
- Keep database credentials and JWT signing secrets outside source control.
- Use a fresh database when applying the provided schema and seed scripts.
- Benchmark results depend on the local machine and database configuration.

## Repository

Source code and project history:

[BankingTransactionSystem on GitHub](https://github.com/Akanksha4568/BankingTransactionSystem.git)
