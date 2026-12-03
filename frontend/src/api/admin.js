
import api from "./client";

// Fetch all bank accounts
export async function getAllAccounts() {
  const { data } = await api.get("/api/admin/accounts");
  return data;
}

// Fetch all customers
export async function getAllCustomers() {
  const { data } = await api.get("/api/admin/customers");
  return data;
}

// Fetch admin dashboard statistics
export async function getDashboardStatistics() {
  const { data } = await api.get("/api/admin/statistics");
  return data;
}
// Fetch all transactions for admin charts
export async function getAllTransactions() {
  const { data } = await api.get("/api/admin/transactions");
  return data;
}

// Fetch all failed transactions with failure reasons
export async function getAllFailedTransactions() {
  const { data } = await api.get("/api/admin/failed-transactions");
  return data;
}
// Fetch applications waiting for admin review.
export async function getPendingApplications() {
  const { data } = await api.get("/api/admin/applications/pending");
  return data;
}

// Approve an account application.
export async function approveApplication(applicationId) {
  const { data } = await api.post(
    `/api/admin/applications/${applicationId}/approve`
  );
  return data;
}

// Reject an account application.
export async function rejectApplication(applicationId, reason) {
  const { data } = await api.post(
    `/api/admin/applications/${applicationId}/reject`,
    { reason }
  );
  return data;
}


// Fetch KYC records waiting for admin review.
export async function getPendingKyc() {
  const { data } = await api.get("/api/admin/kyc/pending");
  return data;
}

// Verify a customer's KYC.
export async function verifyKyc(kycId, remarks) {
  const { data } = await api.post(
    `/api/admin/kyc/${kycId}/verify`,
    { remarks }
  );
  return data;
}

// Reject a customer's KYC.
export async function rejectKyc(kycId, remarks) {
  const { data } = await api.post(
    `/api/admin/kyc/${kycId}/reject`,
    { remarks }
  );
  return data;
}

// View an uploaded KYC document.
export async function getKycDocument(kycId, documentType) {
  const response = await api.get(
    `/api/admin/kyc/${kycId}/documents/${documentType}`,
    { responseType: "blob" }
  );
  return response.data;
}

export async function getTopAccountsByTransactionVolume() {
  const { data } = await api.get("/api/admin/reports/top-accounts");
  return data;
}

export async function getFailedTransactionsByReason() {
  const { data } = await api.get("/api/admin/reports/failed-by-reason");
  return data;
}

export async function getDailyTransactionAmountByType() {
  const { data } = await api.get("/api/admin/reports/daily-amount-by-type");
  return data;
}

export async function getAccountsOverTransactionThreshold(threshold = 5) {
  const { data } = await api.get(
    "/api/admin/reports/accounts-over-threshold",
    { params: { threshold } }
  );
  return data;
}

export async function getCustomerTransactionHistory(customerId) {
  const { data } = await api.get(
    `/api/admin/reports/customers/${customerId}/transactions`
  );
  return data;
}

// Fetch all account applications for the admin portal.
export async function getAllApplications() {
  const { data } = await api.get("/api/admin/applications");
  return data;
}
