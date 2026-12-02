
import api from './client';

export async function loginRequest(payload) {
  const { data } = await api.post('/api/auth/login', payload);
  return data;
}

// Send registration OTP
export async function registerRequest(payload) {
  const { data } = await api.post('/api/auth/register', payload);
  return data;
}

// Verify registration OTP
export async function verifyRegistrationOtp(payload) {
  const { data } = await api.post('/api/auth/verify-otp', payload);
  return data;
}

// Set password after admin approval
export async function setupPasswordRequest(payload) {
  const { data } = await api.post('/api/auth/setup-password', payload);
  return data;
}

// Change temporary password after first login
export async function changeTemporaryPasswordRequest(payload) {
  const { data } = await api.post(
    '/api/auth/change-temporary-password',
    payload
  );
  return data;
}

// Submit KYC details and identity documents
export async function submitKycRequest(details, identityDocument, addressDocument, token) {
  const formData = new FormData();

  formData.append(
    "kycDetails",
    new Blob([JSON.stringify(details)], {
      type: "application/json",
    })
  );

  formData.append("identityDocument", identityDocument);
  formData.append("addressDocument", addressDocument);

  const { data } = await api.post("/api/kyc/submit", formData, {
    headers: {
      "Content-Type": "multipart/form-data",
      "X-KYC-Token": token,
    },
  });

  return data;
}