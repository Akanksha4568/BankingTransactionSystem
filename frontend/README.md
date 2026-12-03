# Banking Transaction System – React Frontend

React + Vite frontend for the Banking Transaction System, integrated with the Spring Boot backend.

## Technology Stack

- React
- Vite
- React Router
- Axios
- JavaScript
- CSS

## Prerequisites

- Node.js (LTS)
- npm
- Banking Transaction System backend

## Run Locally

1. Open a terminal in the `frontend` directory.
2. Install dependencies:

```bash
npm install
```

3. Copy `.env.example` to `.env`, or create `.env` with:

```env
VITE_API_BASE_URL=http://localhost:8080
```

4. Start the development server:

```bash
npm run dev
```

5. Open the URL printed by Vite, normally:

`http://localhost:5173`

## Backend Integration

The frontend communicates with the Spring Boot backend through Axios.

### Authentication and Registration

- `POST /api/auth/register` – Submit registration details and request an email OTP.
- `POST /api/auth/verify-otp` – Verify the registration OTP.
- `POST /api/auth/login` – Authenticate a user.
- `POST /api/auth/setup-password` – Set a password.
- `POST /api/auth/change-temporary-password` – Change a temporary password.

### KYC

- `POST /api/kyc/submit` – Submit KYC details and identity/address documents.

The KYC request uses multipart form data and includes the `X-KYC-Token` header.

### Account Operations

- `GET /api/accounts/my-accounts` – Retrieve accounts belonging to the logged-in user.
- `POST /api/accounts/apply` – Submit a new account application.
- `POST /api/accounts/recipient-lookup` – Find a recipient using their registered phone number.

### Transaction Operations

- `POST /api/transactions/deposit` – Deposit funds.
- `POST /api/transactions/withdraw` – Withdraw funds.
- `POST /api/transactions/transfer` – Transfer funds.
- `GET /api/transactions/history` – Retrieve transaction history.
- `GET /api/transactions/pin/status` – Check transaction PIN status.
- `POST /api/transactions/pin/setup` – Create a transaction PIN.

The transaction-history request supports these query parameters:

- `userId`
- `accountId`
- `page`
- `size`
- `transactionType`
- `status`

### Admin Portal

The frontend admin API integrates with the following endpoints.

**Dashboard and monitoring**

- `GET /api/admin/accounts`
- `GET /api/admin/customers`
- `GET /api/admin/statistics`
- `GET /api/admin/transactions`
- `GET /api/admin/failed-transactions`

**Account applications**

- `GET /api/admin/applications`
- `GET /api/admin/applications/pending`
- `POST /api/admin/applications/{applicationId}/approve`
- `POST /api/admin/applications/{applicationId}/reject`

**KYC management**

- `GET /api/admin/kyc/pending`
- `POST /api/admin/kyc/{kycId}/verify`
- `POST /api/admin/kyc/{kycId}/reject`
- `GET /api/admin/kyc/{kycId}/documents/{documentType}`

**Reports**

- `GET /api/admin/reports/top-accounts`
- `GET /api/admin/reports/failed-by-reason`
- `GET /api/admin/reports/daily-amount-by-type`
- `GET /api/admin/reports/accounts-over-threshold`
- `GET /api/admin/reports/customers/{customerId}/transactions`

## Authentication

The Axios client automatically reads the JWT from browser `sessionStorage` using the key `banking_token`.

When a token is available, it is sent with API requests using:

`Authorization: Bearer <token>`

The token is stored for the current browser session.

## Configuration and CORS

The backend API URL is configurable through the `VITE_API_BASE_URL` environment variable.

If browser requests are blocked by CORS, configure the backend to allow the frontend development origin:

`http://localhost:5173`

## Security Note

This is an educational banking application. The frontend currently uses browser session storage for JWT storage. Production banking applications should use a security architecture appropriate for their deployment environment.