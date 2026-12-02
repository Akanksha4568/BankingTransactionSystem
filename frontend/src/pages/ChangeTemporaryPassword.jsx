
import React, { useState } from "react";
import { useNavigate } from "react-router-dom";
import { LockKeyhole, ShieldCheck } from "lucide-react";

import { changeTemporaryPasswordRequest } from "../api/auth";
import { getErrorMessage } from "../api/client";
import { useAuth } from "../context/AuthContext";

export default function ChangeTemporaryPassword() {
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const { user, signOut } = useAuth();
  const navigate = useNavigate();

  const submit = async (e) => {
    e.preventDefault();
    setError("");

    if (newPassword.length < 8) {
      setError("Password must contain at least 8 characters.");
      return;
    }

    if (newPassword !== confirmPassword) {
      setError("Passwords do not match.");
      return;
    }

    setBusy(true);

    try {
      await changeTemporaryPasswordRequest({
        newPassword,
        confirmPassword,
      });

      signOut();

      navigate("/login", {
        replace: true,
        state: {
          message:
            "Your password has been changed successfully. Please sign in using your new password.",
        },
      });
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-visual">
        <div className="auth-brand">
          <LockKeyhole /> NORTHSTAR BANK
        </div>

        <div className="visual-copy">
          <span className="eyebrow">SECURE YOUR ACCOUNT</span>
          <h1>One more step.<br />Your account, protected.</h1>
          <p>
            Create your permanent password to access your
            Northstar Bank account securely.
          </p>

          <div className="visual-feature">
            <ShieldCheck /> Your security is our priority
          </div>
        </div>

        <div className="visual-footer">
          A smarter way to manage everyday banking.
        </div>
      </div>

      <div className="auth-content">
        <form className="auth-card" onSubmit={submit}>
          <div className="mobile-auth-brand">
            <LockKeyhole /> NORTHSTAR BANK
          </div>

          <span className="eyebrow">PASSWORD UPDATE REQUIRED</span>
          <h2>Create your new password</h2>

          <p className="muted">
            Welcome, {user?.username}. Your temporary password
            has been accepted. Set a new permanent password
            before continuing.
          </p>

          <label>
            New Password
            <input
              type="password"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              autoComplete="new-password"
              placeholder="Enter new password"
              minLength={8}
              required
            />
          </label>

          <label>
            Confirm New Password
            <input
              type="password"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              autoComplete="new-password"
              placeholder="Confirm new password"
              minLength={8}
              required
            />
          </label>

          <p className="muted">
            Your password must contain at least 8 characters.
          </p>

          {error && (
            <div className="notice error">{error}</div>
          )}

          <button className="primary-button full" disabled={busy}>
            {busy ? "Updating password..." : "Set New Password"}
          </button>

          <p className="muted">
            You will be signed out after changing your password.
            Please sign in again with your new password.
          </p>
        </form>

        <small className="auth-legal">
          Protected banking access · Never share your password.
        </small>
      </div>
    </div>
  );
}
