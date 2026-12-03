# Multi-Threaded Banking Transaction Processing System

A full-stack banking transaction processing application built with Java, Spring Boot, PostgreSQL, and React. The project demonstrates secure customer onboarding, account application and approval, concurrent transaction processing, transaction consistency, idempotency, audit logging, and database-backed performance benchmarking.

## Features

- Email OTP-based registration and verification
- Password setup and JWT-based authentication
- Customer profile and KYC submission
- Identity and address document upload
- Admin KYC review and verification
- Savings and current account applications
- Admin account application approval and rejection
- Transaction PIN setup and verification
- Deposit, withdrawal, and account-to-account transfer
- Account ownership validation and recipient lookup
- Paginated transaction history with filters
- Admin dashboard, statistics, and reports
- Bounded multithreaded transaction processing
- Database transactions and account-level locking
- Idempotency keys to prevent duplicate financial processing
- Transaction audit records and failed transaction tracking
- Structured transaction logging
- SQL reports and query execution plan analysis
- Automated tests and a 50,000-transaction performance benchmark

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

- **Controllers:** REST endpoints for authentication, KYC, accounts, transactions, and administration.
- **Services:** Business logic for registration, password setup, KYC, account applications, transaction execution, history, and auditing.
- **Repositories:** Database access using JDBC and JdbcTemplate.
- **Models:** Application data models.
- **DTOs:** Request and response objects.
- **Security:** JWT authentication, BCrypt password hashing, and role-based authorization.
- **Frontend:** React-based customer and admin interfaces.

Transaction processing uses a bounded `ThreadPoolExecutor` backed by an `ArrayBlockingQueue`. Database transactions and row-level locking protect account balance updates from concurrent modification.

Transfers lock accounts in deterministic account-ID order to reduce deadlock risk.

The database relationships are documented in the [Entity Relationship Diagram](docs/er-diagram.md).
The system architecture is available in [Architecture Diagram](docs/architecture.md).

## Project Structure

```text
banking-transaction-system/
├── database/
│   ├── schema.sql
│   ├── schema_actual.sql
│   ├── seed.sql
│   ├── reports.sql
│   ├── explain.sql
│   └── Northstar_Bank_Actual_ERD.png
├── docs/
│   ├── architecture.md
│   ├── design-decisions.md
│   ├── er-diagram.md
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

3. From the project root, apply the verified database schema:

```powershell
psql -U postgres -d banking_transaction_db -f database/schema_actual.sql
```

`database/schema_actual.sql` is the schema export from the project's verified PostgreSQL database. It includes the actual tables, primary keys, foreign keys, unique constraints, check constraints, and indexes.

`database/schema.sql` is an earlier schema script and may not reflect the latest database structure. Use `schema_actual.sql` for the current database setup.

**Important:** Apply the schema only to a fresh database. Do not execute it against an existing database containing application data.

### Sample Data

`database/seed.sql` contains sample records for a fresh database.

The seed script includes a placeholder BCrypt password hash:

```text
REPLACE_WITH_BCRYPT_HASH
```

Replace this placeholder with a valid BCrypt hash before using the seeded account for login. Review the script before running it.

Do not execute the seed script against a database that already contains application data.

## Backend Configuration

The backend configuration is located in:

src/main/resources/application.properties

Required Environment Variables

The application uses the following environment variables:

Variable

Purpose

DB_PASSWORD

PostgreSQL database password

JWT_SECRET

Base64-encoded JWT signing secret

MAIL_USERNAME

Gmail address used to send application emails

MAIL_PASSWORD

Gmail App Password used for SMTP authentication

Configure Environment Variables in PowerShell

Run these commands in the terminal used to start the backend:

$env:DB_PASSWORD = "YOUR_POSTGRES_PASSWORD"

$env:JWT_SECRET = [Convert]::ToBase64String(
[Security.Cryptography.RandomNumberGenerator]::GetBytes(64)
)

$env:MAIL_USERNAME = "your-email@gmail.com"
$env:MAIL_PASSWORD = "YOUR_GMAIL_APP_PASSWORD"

Replace the example values with your actual credentials.

For Gmail SMTP, use a Google App Password rather than your regular Gmail account password.

Generate a fresh JWT secret for your environment and keep it private. The JWT secret must remain stable across application restarts if existing tokens are expected to remain valid.

Database Configuration

The application connects to PostgreSQL using:

Database: banking_transaction_db

Username: postgres

Host: localhost

Port: 5432

The database password is supplied through DB_PASSWORD.

Email Configuration

The application uses Gmail SMTP to send registration OTPs and application-related email notifications.

SMTP configuration:

Host: smtp.gmail.com

Port: 587

Authentication: Enabled

STARTTLS: Enabled

Configure MAIL_USERNAME and MAIL_PASSWORD before starting the backend.

Transaction Processing Configuration

The bounded transaction processor uses these default settings:

banking.transaction-pool.size=10
banking.transaction-pool.queue-capacity=1000

These settings control the worker-thread count and task queue capacity.

KYC Document Upload Configuration

KYC documents are stored outside the public frontend directory.

Default upload directory:

uploads/kyc

Upload limits:

Maximum individual file size: 5 MB

Maximum request size: 10 MB

The application uses multipart requests for KYC document submissions.

Logging Configuration

Application logs are written to:

logs/banking-transaction-system.log

The application uses configurable logging levels for the root logger, banking application, and Spring framework.

Security Notes

Never commit database passwords, Gmail App Passwords, JWT secrets, or other credentials to Git.

Keep environment variables configured in the terminal where the backend is started.

Do not share your JWT signing secret or SMTP credentials.

### Run the Backend

From the project root, run the tests:

```powershell
mvn clean test
```

Start the application:

```powershell
mvn spring-boot:run
```

The backend runs at:

`http://localhost:8080`

Keep the required environment variables set in the terminal where the backend is started.

## Frontend Setup

Open a separate terminal:

```powershell
cd frontend
Copy-Item .env.example .env
npm install
npm run dev
```

The frontend environment file should contain:

```properties
VITE_API_BASE_URL=http://localhost:8080
```

The frontend runs using Vite, normally at:

`http://localhost:5173`

The API client attaches the stored JWT using the `Authorization: Bearer <token>` header for authenticated requests.

## Customer Registration and Account Workflow

The customer onboarding process follows these steps:

1. **Register:** The customer submits username, email, full name, phone, address, and account type.
2. **Email verification:** A registration OTP is sent to the customer's email. The OTP expires after five minutes and has a limited number of attempts.
3. **Password setup:** After email verification, a separate password setup OTP is sent. The customer sets a permanent login password.
4. **KYC submission:** The customer provides KYC details and uploads identity and address documents using the KYC access token.
5. **Login:** The customer logs in using the registered username and password and receives a JWT.
6. **Transaction PIN:** The customer sets a four-digit transaction PIN.
7. **Account application:** The customer submits a savings or current account application.
8. **Admin review:** An administrator verifies the KYC details and approves or rejects the account application.
9. **Account approval:** After approval, the account is created and the customer receives an email notification.

The password chosen during registration is retained when the first account is approved.

## REST API Reference

All endpoints use the `/api` prefix.

### Authentication

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/auth/register` | Public |
| POST | `/api/auth/verify-otp` | Public |
| POST | `/api/auth/setup-password` | Public |
| POST | `/api/auth/login` | Public |
| POST | `/api/auth/change-temporary-password` | Authenticated |

Registration does not require a password. The password is created after email verification.

Registration request example:

```json
{
  "username": "example_user",
  "email": "user@example.com",
  "fullName": "Example User",
  "phone": "9876543210",
  "address": "Example Address",
  "accountType": "SAVINGS"
}
```

Login request:

```json
{
  "username": "example_user",
  "password": "YourPassword123"
}
```

A successful login returns the user information and JWT token.

### KYC

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/kyc/submit` | Submit KYC details and documents |

The KYC submission endpoint uses the `X-KYC-Token` header.

The request is multipart form data and includes:

- `kycDetails`
- `identityDocument`
- `addressDocument`

The customer uploads identity and address proof documents supported by the application.

### Account Management

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/accounts/apply` | Submit an account application |
| GET | `/api/accounts/my-accounts` | Retrieve the authenticated user's accounts |
| POST | `/api/accounts/recipient-lookup` | Look up a recipient by phone |
| GET | `/api/applications/my-applications` | View the customer's submitted applications |

Account application request example:

```json
{
  "accountType": "SAVINGS",
  "pin": "1234",
  "fullName": "Example User",
  "phone": "9876543210",
  "address": "Example Address"
}
```

Supported account types are `SAVINGS` and `CURRENT`.

The application verifies the customer's transaction PIN and checks that the submitted profile details match the stored customer information.

### Transaction PIN

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/transactions/pin/setup` | Set the transaction PIN |
| GET | `/api/transactions/pin/status` | Check whether a PIN is configured |

The transaction PIN is required for financial transactions and account applications.

### Transactions

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/transactions/deposit` | Deposit money |
| POST | `/api/transactions/withdraw` | Withdraw money |
| POST | `/api/transactions/transfer` | Transfer money |
| GET | `/api/transactions/history` | Retrieve transaction history |

Transaction requests include the relevant account details, amount, idempotency key, and transaction PIN.

Use a unique idempotency key for each new transaction request. Reusing a key prevents the same transaction from being financially processed twice.

The authenticated user ID is derived from the JWT. Clients do not need to provide a `userId` field.

Transaction history example:

```text
GET /api/transactions/history?accountId=1&page=0&size=10
```

Optional filters include:

- `transactionType`
- `status`

The history endpoint validates that the requested account belongs to the authenticated user.

The authenticated user ID is derived from the JWT. Clients do not need
to send a `userId` parameter.

Pagination uses `page` (default: `0`) and `size` (default: `10`).

### Admin APIs

These endpoints require the `ADMIN` role.

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/admin/accounts` | View all accounts |
| GET | `/api/admin/customers` | View all customers |
| GET | `/api/admin/transactions` | View all transactions |
| GET | `/api/admin/failed-transactions` | View failed transactions |
| GET | `/api/admin/audit-logs` | View transaction audit records |
| GET | `/api/admin/statistics` | View dashboard statistics |
| GET | `/api/admin/applications` | View all account applications |
| GET | `/api/admin/applications/pending` | View pending account applications |
| POST | `/api/admin/applications/{applicationId}/approve` | Approve an application |
| POST | `/api/admin/applications/{applicationId}/reject` | Reject an application |
| GET | `/api/admin/kyc/pending` | View pending KYC submissions |
| POST | `/api/admin/kyc/{kycId}/verify` | Verify KYC |
| POST | `/api/admin/kyc/{kycId}/reject` | Reject KYC |
| GET | `/api/admin/kyc/{kycId}/documents/{documentType}` | View a submitted KYC document |
| GET | `/api/admin/reports/top-accounts` | Top accounts report |
| GET | `/api/admin/reports/failed-by-reason` | Failed transactions by reason |
| GET | `/api/admin/reports/daily-amount-by-type` | Daily transaction report |
| GET | `/api/admin/reports/accounts-over-threshold` | Accounts exceeding a transaction threshold |
| GET | `/api/admin/reports/customers/{customerId}/transactions` | Customer transaction history report |

The admin interface also supports KYC verification or rejection, account application approval or rejection, and access to submitted KYC documents.

### Authentication Header

For protected endpoints, send:

```text
Authorization: Bearer <JWT_TOKEN>
```

Registration, OTP verification, password setup, and login are public. Protected customer APIs require authentication, and admin APIs require the `ADMIN` role.

## Concurrency and Transaction Integrity

The transaction processing implementation includes:

- A bounded thread pool with configurable worker count and queue capacity
- Database transaction boundaries for transaction execution
- PostgreSQL row-level locking using `SELECT ... FOR UPDATE`
- Consistent account locking order during transfers
- Balance validation to prevent overdrafts
- Idempotency key handling and database uniqueness constraints
- Separate failure processing and transaction audit records

Default configuration:

```properties
banking.transaction-pool.size=10
banking.transaction-pool.queue-capacity=1000
```

These values can be overridden through application configuration or JVM system properties.

## Database Scripts and ERD

The `database/` directory contains:

| File | Description |
|---|---|
| `schema_actual.sql` | Verified database schema export |
| `schema.sql` | Earlier schema script |
| `seed.sql` | Sample data for a fresh database |
| `reports.sql` | Analytical SQL reports |
| `explain.sql` | EXPLAIN ANALYZE queries |
| `Northstar_Bank_Actual_ERD.png` | Actual database ERD |

The actual database contains 11 tables covering users, customers, accounts, account applications, KYC, transactions, transaction failures, registration verification, password setup, and transaction auditing.

The analytical reports cover:

1. Top accounts by transaction volume
2. Failed transactions grouped by reason
3. Daily transaction amounts by transaction type
4. Accounts exceeding a transaction threshold
5. Customer transaction history

The execution-plan script uses `EXPLAIN (ANALYZE, BUFFERS)` to inspect query execution.

## Logging

The application uses SLF4J with Logback.

The configured log file is:

```text
logs/banking-transaction-system.log
```

Transaction logs include relevant details such as:

- Transaction ID when available
- Account ID or source and destination account IDs
- Operation and result
- Processing thread
- Execution duration
- Failure category

Sensitive credentials and passwords should not be logged. Log files are excluded from Git.

## Automated Testing

Run the backend test suite:

```powershell
mvn clean test
```

The tests cover transaction services, validation, execution, idempotency, concurrency, and rollback behavior.

The project includes a database-backed load benchmark that submits 50,000 deposit transactions and verifies transaction records, audit records, and final account balances.

## Performance Benchmark

The benchmark processes 50,000 database-backed deposit transactions and verifies transaction records, audit records, and final account balances.

### Historical Performance Comparison

| Worker threads | Execution time | Throughput |
|---:|---:|---:|
| 1 | 125.71 seconds | 397.74 TPS |
| 5 | 42.73 seconds | 1,170.18 TPS |
| 10 | 46.13 seconds | 1,083.84 TPS |
| 20 | 60.82 seconds | 822.12 TPS |

Five workers achieved the highest throughput in this historical comparison.

### Latest Benchmark Run

A subsequent run using 10 worker threads reported:

| Metric | Result |
|---|---:|
| Submitted transactions | 50,000 |
| Successful transactions | 50,000 |
| Failed transactions | 0 |
| Execution time | 72.65 seconds |
| Throughput | 688.25 TPS |
| Database transaction records | 50,000 |
| Audit records | 50,000 |
| Account balance validation | Passed |

The latest run is a separate measurement and is not mixed with the historical comparison.

These results are environment-specific measurements, not production capacity guarantees. The benchmark uses a deposit-only workload over ten accounts. Results may vary with machine load, JVM warm-up, and database state.

See `docs/performance-analysis.md` for benchmark methodology, observations, and limitations.
## Important Notes

- This is an educational banking transaction processing project, not a production banking platform.
- Transactions are simulated within the application; no real bank, ATM, or payment network is integrated.
- Keep database credentials, SMTP credentials, and JWT signing secrets outside source control.
- Use a fresh database when applying the schema and seed scripts.
- Benchmark results depend on the local machine and database configuration.

## Repository

Source code and project history:

[BankingTransactionSystem on GitHub](https://github.com/Akanksha4568/BankingTransactionSystem)


