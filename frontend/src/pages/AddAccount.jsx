
import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Wallet,
  PiggyBank,
  Building2,
  ShieldCheck,
  ArrowLeft,
  CheckCircle2
} from 'lucide-react';

import { createAccountRequest } from '../api/transactions';
import { getErrorMessage } from '../api/client';

export default function AddAccount() {
  const [accountType, setAccountType] = useState('SAVINGS');

  const [formData, setFormData] = useState({
    pin: '',
    fullName: '',
    phone: '',
    address: ''
  });

  const [error, setError] = useState('');
  const [application, setApplication] = useState(null);
  const [busy, setBusy] = useState(false);

  const handleChange = (e) => {
    const { name, value } = e.target;

    setFormData((previous) => ({
      ...previous,
      [name]: value
    }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    setError('');
    setApplication(null);

    if (!/^\d{4}$/.test(formData.pin)) {
      setError('Please enter your valid 4-digit transaction PIN.');
      return;
    }

    if (
      !formData.fullName.trim() ||
      !formData.phone.trim() ||
      !formData.address.trim()
    ) {
      setError('Please complete all customer verification details.');
      return;
    }

    setBusy(true);

    try {
      const data = await createAccountRequest({
        accountType,
        pin: formData.pin,
        fullName: formData.fullName.trim(),
        phone: formData.phone.trim(),
        address: formData.address.trim()
      });

      setApplication(data);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="add-account-page">
      <Link to="/" className="back-dashboard-link">
        <ArrowLeft size={17} />
        Back to Dashboard
      </Link>

      <div className="add-account-heading">
        <span className="eyebrow">ACCOUNT SERVICES</span>
        <h1>Open a New Account</h1>
        <p>
          Choose an account that suits your banking needs.
          Verify your transaction PIN and confirm your registered
          customer details to continue.
        </p>
      </div>

      <div className="add-account-card">
        <div className="add-account-card-heading">
          <div className="add-account-icon">
            <Wallet size={25} />
          </div>
          <div>
            <h2>Choose Account Type</h2>
            <p>Select one of the account options below.</p>
          </div>
        </div>

        {error && <div className="add-account-error">{error}</div>}

        {application && (
          <div className="add-account-success">
            <CheckCircle2 size={19} />
            <div>
              <strong>Application submitted successfully!</strong>
              <p>
                Your application #{application.applicationId} is pending
                admin review. Your new account will be created after
                approval and KYC verification.
              </p>
              <p>Status: {application.status}</p>
            </div>
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div className="account-type-options">
            <button
              type="button"
              className={`account-type-card ${accountType === 'SAVINGS' ? 'selected' : ''}`}
              onClick={() => setAccountType('SAVINGS')}
              disabled={busy || !!application}
            >
              <div className="account-type-top">
                <div className="account-type-icon savings-icon">
                  <PiggyBank size={27} />
                </div>
                <span className="account-radio">
                  {accountType === 'SAVINGS' && <span />}
                </span>
              </div>
              <h3>Savings Account</h3>
              <p>
                A simple account for everyday banking
                and building your savings.
              </p>
              <span className="account-type-tag">PERSONAL BANKING</span>
            </button>

            <button
              type="button"
              className={`account-type-card ${accountType === 'CURRENT' ? 'selected' : ''}`}
              onClick={() => setAccountType('CURRENT')}
              disabled={busy || !!application}
            >
              <div className="account-type-top">
                <div className="account-type-icon current-icon">
                  <Building2 size={27} />
                </div>
                <span className="account-radio">
                  {accountType === 'CURRENT' && <span />}
                </span>
              </div>
              <h3>Current Account</h3>
              <p>
                An account option designed for
                frequent business transactions.
              </p>
              <span className="account-type-tag">BUSINESS BANKING</span>
            </button>
          </div>

          <div className="account-preview">
            <div className="preview-left">
              <span>SELECTED ACCOUNT</span>
              <strong>{accountType} ACCOUNT</strong>
              <small>Initial balance: ₹0.00</small>
            </div>
            <div className="preview-wallet">
              <Wallet size={27} />
            </div>
          </div>

          <div className="application-verification-section">
            <h3>Customer Details Verification</h3>
            <p>
              Enter the details exactly as registered with your bank.
              These will be checked against your existing customer profile.
            </p>

            <div className="application-form-field">
              <label htmlFor="fullName">Registered Full Name</label>
              <input
                id="fullName"
                type="text"
                name="fullName"
                placeholder="Enter your registered full name"
                value={formData.fullName}
                onChange={handleChange}
                disabled={busy || !!application}
                required
              />
            </div>

            <div className="application-form-field">
              <label htmlFor="phone">Registered Phone Number</label>
              <input
                id="phone"
                type="tel"
                name="phone"
                placeholder="Enter your registered phone number"
                value={formData.phone}
                onChange={handleChange}
                disabled={busy || !!application}
                required
              />
            </div>

            <div className="application-form-field">
              <label htmlFor="address">Registered Address</label>
              <textarea
                id="address"
                name="address"
                placeholder="Enter your registered address"
                value={formData.address}
                onChange={handleChange}
                disabled={busy || !!application}
                rows={3}
                required
              />
            </div>

            <div className="application-form-field">
              <label htmlFor="pin">Transaction PIN</label>
              <input
                id="pin"
                type="password"
                name="pin"
                placeholder="Enter your 4-digit transaction PIN"
                value={formData.pin}
                onChange={(e) => {
                  const value = e.target.value.replace(/\D/g, '').slice(0, 4);
                  setFormData((previous) => ({
                    ...previous,
                    pin: value
                  }));
                }}
                inputMode="numeric"
                maxLength={4}
                autoComplete="off"
                disabled={busy || !!application}
                required
              />
              <small>
                Your existing transaction PIN is required for verification.
              </small>
            </div>
          </div>

          <div className="account-security-note">
            <ShieldCheck size={19} />
            <span>
              Your PIN and customer details are securely verified
              before your application is submitted.
            </span>
          </div>

          <button
            type="submit"
            className="create-account-submit"
            disabled={busy || !!application}
          >
            {busy
              ? 'Submitting Application...'
              : application
                ? 'Application Submitted'
                : 'Submit Account Application'}
          </button>
        </form>
      </div>

      <p className="add-account-footer">
        Secure Banking · Simple Account Management
      </p>
    </div>
  );
}
