
import React, { useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { Landmark } from "lucide-react";
import { setupPasswordRequest } from "../api/auth";
import { getErrorMessage } from "../api/client";

export default function SetupPassword() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  const [email, setEmail] = useState(searchParams.get("email") || "");
  const [otp, setOtp] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [busy, setBusy] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setSuccess("");

    if (password !== confirmPassword) {
      setError("Passwords do not match.");
      return;
    }

    setBusy(true);

    try {
      const data = await setupPasswordRequest({
        email,
        otp: otp.trim(),
        password,
        confirmPassword,
      });

      setSuccess(data?.message || "Password set successfully.");

     setTimeout(() => navigate("/submit-kyc"), 1500);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="register-page">
      <div className="register-card">
        <div className="register-brand">
          <Landmark /> NORTHSTAR BANK
        </div>

        <span className="eyebrow">ACCOUNT ACTIVATION</span>
        <h1>Set your password</h1>
        <p className="muted">
          Enter the OTP sent to your email and choose a new password.
        </p>

        <form onSubmit={handleSubmit} className="register-grid">
          <label className="wide">
            Email address
            <input
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
            />
          </label>

          <label className="wide">
            Email OTP
            <input
              type="text"
              value={otp}
              onChange={(e) => setOtp(e.target.value)}
              maxLength={6}
              placeholder="Enter your OTP"
              required
            />
          </label>

          <label className="wide">
            New password
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              minLength={8}
              required
            />
          </label>

          <label className="wide">
            Confirm password
            <input
              type="password"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              minLength={8}
              required
            />
          </label>

          {error && <div className="notice error wide">{error}</div>}
          {success && <div className="notice wide">{success}</div>}

          <button
            type="submit"
            className="primary-button full wide"
            disabled={busy}
          >
            {busy ? "Setting password..." : "Set Password"}
          </button>
        </form>

        <p className="auth-switch">
          <Link to="/login">Back to Sign in</Link>
        </p>
      </div>
    </div>
  );
}
