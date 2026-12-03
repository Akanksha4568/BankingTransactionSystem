
import React, { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Landmark } from "lucide-react";
import {
  registerRequest,
  verifyRegistrationOtp,
} from "../api/auth";
import { getErrorMessage } from "../api/client";

export default function Register() {
  const [form, setForm] = useState({
    username: "",
    email: "",
    fullName: "",
    phone: "",
    address: "",
    accountType: "SAVINGS",
  });

  const [otp, setOtp] = useState("");
  const [otpStage, setOtpStage] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [busy, setBusy] = useState(false);

  const navigate = useNavigate();

  const update = (e) => {
    setForm({ ...form, [e.target.name]: e.target.value });
  };

  const submitRegistration = async (e) => {
    e.preventDefault();
    setError("");
    setSuccess("");
    setBusy(true);

    try {
      const data = await registerRequest(form);
      setOtpStage(true);
      setSuccess(
        data?.message || "OTP sent to your registered email address."
      );
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const verifyOtp = async (e) => {
    e.preventDefault();
    setError("");
    setSuccess("");
    setBusy(true);

    try {
      const data = await verifyRegistrationOtp({
        email: form.email,
        otp: otp.trim(),
      });

      if (!data?.kycToken) {
        throw new Error("KYC access token was not received. Please contact support.");
      }

      sessionStorage.setItem("kycToken", data.kycToken);
      sessionStorage.setItem("kycEmail", form.email);
      sessionStorage.setItem("applicationId", String(data.applicationId));

      setSuccess(
        "Email verified! A password setup OTP has been sent to your email."
      );

      navigate(`/setup-password?email=${encodeURIComponent(form.email)}`);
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

        <span className="eyebrow">
          {otpStage ? "EMAIL VERIFICATION" : "GET STARTED"}
        </span>

        <h1>
          {otpStage ? "Verify your email" : "Apply for an account"}
        </h1>

        <p className="muted">
          {otpStage
            ? `Enter the OTP sent to ${form.email}.`
            : "Submit your details to apply for a bank account."}
        </p>

        {!otpStage ? (
          <form onSubmit={submitRegistration} className="register-grid">
            {[
              ["fullName", "Full name", "text"],
              ["username", "Username", "text"],
              ["email", "Email address", "email"],
              ["phone", "Phone number", "tel"],
              ["address", "Address", "text"],
            ].map(([name, label, type]) => (
              <label
                key={name}
                className={name === "address" ? "wide" : ""}
              >
                {label}
                <input
                  name={name}
                  type={type}
                  value={form[name]}
                  onChange={update}
                  required
                />
              </label>
            ))}

            <label className="wide">
              Account type
              <select
                name="accountType"
                value={form.accountType}
                onChange={update}
                required
              >
                <option value="SAVINGS">Savings Account</option>
                <option value="CURRENT">Current Account</option>
              </select>
            </label>

            {error && <div className="notice error wide">{error}</div>}
            {success && <div className="notice wide">{success}</div>}

            <button
              className="primary-button full wide"
              disabled={busy}
            >
              {busy ? "Sending OTP..." : "Send Verification OTP"}
            </button>
          </form>
        ) : (
          <form onSubmit={verifyOtp} className="register-grid">
            <label className="wide">
              Email OTP
              <input
                type="text"
                value={otp}
                onChange={(e) => setOtp(e.target.value)}
                placeholder="Enter the OTP received by email"
                maxLength={6}
                required
              />
            </label>

            {error && <div className="notice error wide">{error}</div>}
            {success && <div className="notice wide">{success}</div>}

            <button
              className="primary-button full wide"
              disabled={busy}
            >
              {busy ? "Verifying..." : "Verify Email"}
            </button>

            <button
              type="button"
              className="secondary-button full wide"
              disabled={busy}
              onClick={() => {
                setOtpStage(false);
                setOtp("");
                setError("");
                setSuccess("");
              }}
            >
             Didn't receive the OTP? Go back
            </button>
          </form>
        )}

        <p className="auth-switch">
          Already registered? <Link to="/login">Sign in</Link>
        </p>
      </div>
    </div>
  );
}
