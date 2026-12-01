
import React, { useEffect, useState } from "react";
import { useAuth } from "../context/AuthContext";
import Notice from "./Notice";
import { getErrorMessage } from "../api/client";
import {
  getMyAccounts,
  lookupRecipientByPhone
} from "../api/transactions";

const makeKey = (prefix) =>
  `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 9)}`;

export default function TransactionForm({ kind, submit }) {
  const { user } = useAuth();

  const [accounts, setAccounts] = useState([]);
  const [accountId, setAccountId] = useState("");
  const [amount, setAmount] = useState("");

  const [recipientPhone, setRecipientPhone] = useState("");
  const [recipient, setRecipient] = useState(null);
  const [toAccountId, setToAccountId] = useState("");
  const [lookupBusy, setLookupBusy] = useState(false);

  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [result, setResult] = useState(null);

  const [showPasswordModal, setShowPasswordModal] = useState(false);
  const [confirmationPassword, setConfirmationPassword] = useState("");

  const isDeposit = kind === "deposit";
  const isTransfer = kind === "transfer";

  const title = isDeposit
    ? "Add money"
    : isTransfer
      ? "Transfer money"
      : "Withdraw money";

  const loadAccounts = async () => {
    setLoading(true);

    try {
      setError("");

      const data = await getMyAccounts();

      const list = Array.isArray(data)
        ? data
        : Array.isArray(data?.accounts)
          ? data.accounts
          : [];

      setAccounts(list);

      setAccountId((previous) =>
        list.some((account) =>
          String(account.accountId) === String(previous)
        )
          ? previous
          : ""
      );
    } catch (err) {
      setAccounts([]);
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAccounts();
  }, []);

  const accountLabel = (account) => {
    const balance = Number(account.balance || 0).toFixed(2);

    return `Account #${account.accountId} - ${account.accountType} - ₹${balance}`;
  };

  const handleRecipientLookup = async () => {
    setError("");
    setRecipient(null);
    setToAccountId("");

    const phone = recipientPhone.trim();

    if (!/^[0-9]{10}$/.test(phone)) {
      setError("Enter a valid 10-digit recipient phone number.");
      return;
    }

    try {
      setLookupBusy(true);

      const data = await lookupRecipientByPhone(phone);

      setRecipient(data);

      if (!data.accounts || data.accounts.length === 0) {
        setError("No active accounts found for this recipient.");
      }
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLookupBusy(false);
    }
  };

  const executeTransaction = async (password = null) => {
    if (!user?.userId) {
      setError("Your session has expired. Please log in again.");
      return;
    }

    const payload = {
      userId: user.userId,
      amount: Number(amount),
      idempotencyKey: makeKey(kind.toUpperCase()),
    };

    if (isTransfer) {
      payload.fromAccountId = Number(accountId);
      payload.toAccountId = Number(toAccountId);
      payload.confirmationPassword = password;
    } else {
      payload.accountId = Number(accountId);
    }

    try {
      setBusy(true);
      setError("");

      const data = await submit(payload);

      setResult(data || { status: "SUCCESS" });
      setAmount("");

      if (isTransfer) {
        setRecipientPhone("");
        setRecipient(null);
        setToAccountId("");
        setConfirmationPassword("");
        setShowPasswordModal(false);
      }

      await loadAccounts();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    setError("");
    setResult(null);

    if (!accountId) {
      setError("Please select your source bank account.");
      return;
    }

    if (!amount || !Number.isFinite(Number(amount)) || Number(amount) <= 0) {
      setError("Enter an amount greater than zero.");
      return;
    }

    if (isTransfer) {
      if (!recipient) {
        setError("Please find the recipient using their phone number first.");
        return;
      }

      if (!toAccountId) {
        setError("Please select the recipient's bank account.");
        return;
      }

      if (String(accountId) === String(toAccountId)) {
        setError("Source and recipient accounts must be different.");
        return;
      }

      // Ask for password before executing the transfer.
      setConfirmationPassword("");
      setShowPasswordModal(true);
      return;
    }

    await executeTransaction();
  };

  const handlePasswordConfirmation = async () => {
    if (!confirmationPassword.trim()) {
      setError("Please enter your login password.");
      return;
    }

    await executeTransaction(confirmationPassword);
  };

  const cancelPasswordConfirmation = () => {
    setShowPasswordModal(false);
    setConfirmationPassword("");
    setError("");
  };

  return (
    <div className="form-layout">
      <div className="form-intro">
        <div className="section-icon">
          {isDeposit ? "\u2193" : isTransfer ? "\u21C4" : "\u2191"}
        </div>

        <p className="eyebrow">MONEY MOVEMENT</p>

        <h1>{title}</h1>

        <p>
          {isDeposit
            ? "Move funds into your account."
            : isTransfer
              ? "Send money using the recipient's registered phone number."
              : "Withdraw funds from your account."}
        </p>

        <div className="secure-note">
          {"\uD83D\uDD12"}{" "}
          <span>
            Transactions are submitted securely to your bank server.
          </span>
        </div>
      </div>

      <form className="panel transaction-form" onSubmit={handleSubmit}>
        <div className="panel-heading">
          <div>
            <h2>Transaction details</h2>
            <p>Select an account and enter the amount.</p>
          </div>

          <span className="step-pill">01 / DETAILS</span>
        </div>

        {loading ? (
          <div className="accounts-loading">
            <p>Loading your accounts...</p>
          </div>
        ) : accounts.length === 0 ? (
          <Notice type="error">
            {error || "No bank accounts found. Please create an account first."}
          </Notice>
        ) : (
          <>
            <label className="transaction-field">
              {isTransfer ? "From Account" : "Select Bank Account"}

              <select
                className="account-select"
                value={accountId}
                onChange={(e) => setAccountId(e.target.value)}
                required
              >
                <option value="">Choose your account</option>

                {accounts.map((account) => (
                  <option
                    key={account.accountId}
                    value={String(account.accountId)}
                  >
                    {accountLabel(account)}
                  </option>
                ))}
              </select>
            </label>

            {isTransfer && (
              <>
                <label className="transaction-field">
                  Recipient Phone Number

                  <input
                    type="tel"
                    inputMode="numeric"
                    maxLength="10"
                    value={recipientPhone}
                    onChange={(e) => {
                      setRecipientPhone(e.target.value);
                      setRecipient(null);
                      setToAccountId("");
                    }}
                    placeholder="Enter 10-digit registered phone number"
                    required
                  />
                </label>

                <button
                  type="button"
                  className="primary-button full"
                  onClick={handleRecipientLookup}
                  disabled={lookupBusy || busy}
                >
                  {lookupBusy ? "Searching..." : "Find Recipient"}
                </button>

                {recipient && (
                  <div className="transaction-field">
                    <p>
                      Recipient: <strong>{recipient.fullName}</strong>
                    </p>

                    <label className="transaction-field">
                      Select Recipient Account

                      <select
                        className="account-select"
                        value={toAccountId}
                        onChange={(e) => setToAccountId(e.target.value)}
                        required
                      >
                        <option value="">
                          Choose recipient account
                        </option>

                        {recipient.accounts.map((account) => (
                          <option
                            key={account.accountId}
                            value={String(account.accountId)}
                          >
                            {account.accountType} - {account.maskedAccountNumber}
                          </option>
                        ))}
                      </select>
                    </label>
                  </div>
                )}
              </>
            )}

            <label className="transaction-field">
              Amount (INR)

              <div className="amount-input">
                <span>{"\u20B9"}</span>

                <input
                  type="number"
                  min="0.01"
                  step="0.01"
                  value={amount}
                  onChange={(e) => setAmount(e.target.value)}
                  placeholder="0.00"
                  required
                />
              </div>
            </label>
          </>
        )}

        {error && accounts.length > 0 && !showPasswordModal && (
          <Notice type="error">{error}</Notice>
        )}

        {result && (
          <Notice>
            Transaction submitted. Status:{" "}
            <strong>{result.status || "SUCCESS"}</strong>

            {result.transactionId
              ? ` · Transaction #${result.transactionId}`
              : ""}
          </Notice>
        )}

        <button
          type="submit"
          className="primary-button full"
          disabled={
            busy ||
            loading ||
            accounts.length === 0 ||
            (isTransfer && (!recipient || !toAccountId))
          }
        >
          {busy
            ? "Processing..."
            : `Confirm ${
                isDeposit
                  ? "deposit"
                  : isTransfer
                    ? "transfer"
                    : "withdrawal"
              }`}
        </button>

        <p className="fine-print">
          A unique transaction reference is generated automatically for each
          submission.
        </p>
      </form>

      {showPasswordModal && (
        <div className="confirmation-overlay">
          <div
            className="confirmation-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="password-confirmation-title"
          >
            <h2 id="password-confirmation-title">
              Confirm Your Transfer
            </h2>

            <p>
              You are about to transfer <strong>₹{Number(amount).toFixed(2)}</strong>.
              Enter your login password to authorize this transaction.
            </p>

            <label className="transaction-field">
              Login Password

              <input
                type="password"
                value={confirmationPassword}
                onChange={(e) => {
                  setConfirmationPassword(e.target.value);
                  setError("");
                }}
                placeholder="Enter your password"
                autoComplete="current-password"
                disabled={busy}
                autoFocus
              />
            </label>

            {error && (
              <Notice type="error">{error}</Notice>
            )}

            <div className="confirmation-actions">
              <button
                type="button"
                className="secondary-button"
                onClick={cancelPasswordConfirmation}
                disabled={busy}
              >
                Cancel
              </button>

              <button
                type="button"
                className="primary-button"
                onClick={handlePasswordConfirmation}
                disabled={busy || !confirmationPassword}
              >
                {busy ? "Verifying..." : "Verify & Transfer"}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
