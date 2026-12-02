
import React, { useEffect, useState } from "react";
import { useAuth } from "../context/AuthContext";
import Notice from "./Notice";
import { getErrorMessage } from "../api/client";
import {
  getMyAccounts,
  lookupRecipientByPhone,
  getTransactionPinStatus,
  setupTransactionPin,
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

  const [showPinModal, setShowPinModal] = useState(false);
  const [pinMode, setPinMode] = useState("verify");
  const [pin, setPin] = useState("");
  const [confirmPin, setConfirmPin] = useState("");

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
        list.some(
          (account) =>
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

  useEffect(() => {
    setResult(null);
    setError("");
  }, [kind]);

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

  const executeTransaction = async (transactionPin) => {
    if (!user?.userId) {
      setError("Your session has expired. Please log in again.");
      return;
    }

    const payload = {
      userId: user.userId,
      amount: Number(amount),
      idempotencyKey: makeKey(kind.toUpperCase()),
      pin: transactionPin,
    };

    if (isTransfer) {
      payload.fromAccountId = Number(accountId);
      payload.toAccountId = Number(toAccountId);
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
      }

      setPin("");
      setConfirmPin("");
      setShowPinModal(false);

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

    if (
      !amount ||
      !Number.isFinite(Number(amount)) ||
      Number(amount) <= 0
    ) {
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
    }

    try {
      setBusy(true);

      const hasPin = await getTransactionPinStatus();

      setPin("");
      setConfirmPin("");
      setPinMode(hasPin ? "verify" : "setup");
      setShowPinModal(true);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handlePinConfirmation = async () => {
    setError("");

    if (!/^[0-9]{4}$/.test(pin)) {
      setError("Your transaction PIN must contain exactly 4 digits.");
      return;
    }

    if (pinMode === "setup") {
      if (!/^[0-9]{4}$/.test(confirmPin)) {
        setError("Please confirm your 4-digit transaction PIN.");
        return;
      }

      if (pin !== confirmPin) {
        setError("The PINs do not match. Please try again.");
        return;
      }

      try {
        setBusy(true);

        await setupTransactionPin(pin, confirmPin);

        // PIN has been created. Use it to authorize this transaction.
        setPinMode("verify");
        setConfirmPin("");

        await executeTransaction(pin);
      } catch (err) {
        setError(getErrorMessage(err));
      } finally {
        setBusy(false);
      }

      return;
    }

    await executeTransaction(pin);
  };

  const cancelPinConfirmation = () => {
    setShowPinModal(false);
    setPin("");
    setConfirmPin("");
    setError("");
  };

  const transactionName = isDeposit
    ? "deposit"
    : isTransfer
      ? "transfer"
      : "withdrawal";

  return (
    <div className="form-layout">
      <div className="form-intro">
        <div className="section-icon">
          {isDeposit ? "↓" : isTransfer ? "⇄" : "↑"}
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
          {"🔒"}{" "}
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
                onChange={(e) => {
                  setAccountId(e.target.value);
                  setResult(null);
                }}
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
                <span>₹</span>

                <input
                  type="number"
                  min="0.01"
                  step="0.01"
                  value={amount}
                  onChange={(e) => {
                    setAmount(e.target.value);
                    setResult(null);
                  }}
                  placeholder="0.00"
                  required
                />
              </div>
            </label>
          </>
        )}

        {error && accounts.length > 0 && !showPinModal && (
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
            ? "Please wait..."
            : `Confirm ${transactionName}`}
        </button>

        <p className="fine-print">
          A unique transaction reference is generated automatically for each
          submission.
        </p>
      </form>

      {showPinModal && (
        <div className="confirmation-overlay">
          <div
            className="confirmation-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="pin-confirmation-title"
          >
            <h2 id="pin-confirmation-title">
              {pinMode === "setup"
                ? "Create Transaction PIN"
                : "Authorize Transaction"}
            </h2>

            <p>
              You are about to {transactionName}{" "}
              <strong>₹{Number(amount).toFixed(2)}</strong>.
              {pinMode === "setup"
                ? " Create a 4-digit PIN to secure your future transactions."
                : " Enter your 4-digit transaction PIN to continue."}
            </p>

            <label className="transaction-field">
              {pinMode === "setup" ? "Create 4-digit PIN" : "Transaction PIN"}

              <input
                type="password"
                inputMode="numeric"
                pattern="[0-9]{4}"
                maxLength={4}
                value={pin}
                onChange={(e) => {
                  setPin(e.target.value.replace(/[^0-9]/g, "").slice(0, 4));
                  setError("");
                }}
                placeholder="Enter 4-digit PIN"
                autoComplete="new-password"
                disabled={busy}
                autoFocus
              />
            </label>

            {pinMode === "setup" && (
              <label className="transaction-field">
                Confirm 4-digit PIN

                <input
                  type="password"
                  inputMode="numeric"
                  pattern="[0-9]{4}"
                  maxLength={4}
                  value={confirmPin}
                  onChange={(e) => {
                    setConfirmPin(
                      e.target.value.replace(/[^0-9]/g, "").slice(0, 4)
                    );
                    setError("");
                  }}
                  placeholder="Re-enter 4-digit PIN"
                  autoComplete="new-password"
                  disabled={busy}
                />
              </label>
            )}

            {error && (
              <Notice type="error">{error}</Notice>
            )}

            <div className="confirmation-actions">
              <button
                type="button"
                className="secondary-button"
                onClick={cancelPinConfirmation}
                disabled={busy}
              >
                Cancel
              </button>

              <button
                type="button"
                className="primary-button"
                onClick={handlePinConfirmation}
                disabled={
                  busy ||
                  pin.length !== 4 ||
                  (pinMode === "setup" && confirmPin.length !== 4)
                }
              >
                {busy
                  ? "Please wait..."
                  : pinMode === "setup"
                    ? "Create PIN & Continue"
                    : "Verify & Continue"}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
