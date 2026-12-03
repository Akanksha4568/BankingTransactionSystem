
import api from './client';

// Fetch all accounts belonging to the logged-in user
export async function getMyAccounts() {
  const { data } = await api.get('/api/accounts/my-accounts');
  return data;
}

// Deposit
export async function depositRequest(payload) {
  const { data } = await api.post('/api/transactions/deposit', payload);
  return data;
}

// Withdrawal
export async function withdrawRequest(payload) {
  const { data } = await api.post('/api/transactions/withdraw', payload);
  return data;
}

// Transfer
export async function transferRequest(payload) {
  const { data } = await api.post('/api/transactions/transfer', payload);
  return data;
}

// Check whether the logged-in user has already created a transaction PIN
export async function getTransactionPinStatus() {
  const { data } = await api.get('/api/transactions/pin/status');
  return data;
}

// Create the transaction PIN for the logged-in user
export async function setupTransactionPin(pin, confirmPin) {
  const { data } = await api.post('/api/transactions/pin/setup', {
    pin,
    confirmPin,
  });
  return data;
}
// Transaction history
export async function historyRequest({
  accountId,
  page = 0,
  size = 10,
  transactionType,
  status,
}) {
  const { data } = await api.get('/api/transactions/history', {
    params: {
      accountId,
      page,
      size,
      ...(transactionType ? { transactionType } : {}),
      ...(status ? { status } : {}),
    },
  });

  return data;
}

// Apply for a new account
// Apply for a new account with PIN and customer-detail verification
export async function createAccountRequest(payload) {
  const { data } = await api.post('/api/accounts/apply', payload);
  return data;
}

// Find a recipient using their registered phone number
export async function lookupRecipientByPhone(phone) {
  const { data } = await api.post('/api/accounts/recipient-lookup', {
    phone,
  });

  return data;
}

// Fetch onboarding status after login
export async function getOnboardingStatus() {
  const { data } = await api.get("/api/accounts/onboarding-status");
  return data;
}

// Submit account application after PIN setup
export async function submitApplicationAfterPin(pin) {
  const { data } = await api.post(
    "/api/accounts/apply-after-pin",
    { pin }
  );
  return data;
}
