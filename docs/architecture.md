# System Architecture

## High-Level Architecture

```mermaid
flowchart TB
    U[Customer / User] --> FE[React Frontend - User Portal]
    A[Administrator] --> AF[React Frontend - Admin Portal]

    FE --> API[Spring Boot REST API]
    AF --> API

    API --> SEC[JWT Authentication and Authorization]
    SEC --> CTRL[REST Controllers]

    CTRL --> AUTH[Authentication and Registration Services]
    CTRL --> APP[Account Application and KYC Services]
    CTRL --> TX[Transaction Execution Services]
    CTRL --> ADM[Admin and Reporting Services]

    AUTH --> DB[(PostgreSQL Database)]
    APP --> DB
    ADM --> DB

    TX --> DEP[Deposit Service]
    TX --> WTH[Withdrawal Service]
    TX --> TRF[Transfer Service]

    DEP --> REPO[Repositories / JdbcTemplate]
    WTH --> REPO
    TRF --> REPO

    REPO --> DB

    TX --> LOCK[Account Row Locking]
    TX --> IDEM[Idempotency Validation]
    TX --> FAIL[Failure Processing - REQUIRES_NEW]

    FAIL --> DB

    AUTH --> EMAIL[Email / OTP Notifications]
    APP --> EMAIL
