
import React, { useState } from "react";
import { useNavigate } from "react-router-dom";
import { Landmark } from "lucide-react";
import { submitKycRequest } from "../api/auth";
import { getErrorMessage } from "../api/client";

export default function SubmitKyc() {
  const navigate = useNavigate();

  const [form, setForm] = useState({
    dateOfBirth: "",
    occupation: "",
    city: "",
    state: "",
    pinCode: "",
    documentType: "PAN_CARD",
    documentNumber: "",
  });

  const [identityDocument, setIdentityDocument] = useState(null);
  const [addressDocument, setAddressDocument] = useState(null);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const update = (e) => {
    setForm({ ...form, [e.target.name]: e.target.value });
  };

  const submitKyc = async (e) => {
    e.preventDefault();
    setError("");

    const token = sessionStorage.getItem("kycToken");

    if (!token) {
      setError("Your KYC session has expired. Please register again.");
      return;
    }

    if (!identityDocument || !addressDocument) {
      setError("Please upload both identity and address proof documents.");
      return;
    }

    setBusy(true);

    try {
      await submitKycRequest(
        form,
        identityDocument,
        addressDocument,
        token
      );

      sessionStorage.removeItem("kycToken");
      sessionStorage.removeItem("kycEmail");
      sessionStorage.removeItem("applicationId");

      navigate("/login", {
        state: {
          message:
            "KYC submitted successfully! Your application is awaiting admin review.",
        },
      });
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

        <span className="eyebrow">IDENTITY VERIFICATION</span>

        <h1>Complete your KYC</h1>

        <p className="muted">
          Provide your details and upload the required documents
          to continue with your account application.
        </p>

        <form onSubmit={submitKyc} className="register-grid">
          <label>
            Date of birth
            <input
              type="date"
              name="dateOfBirth"
              value={form.dateOfBirth}
              onChange={update}
              max={new Date().toISOString().split("T")[0]}
              required
            />
          </label>

          <label>
            Occupation
            <input
              name="occupation"
              value={form.occupation}
              onChange={update}
              placeholder="e.g. Software Engineer"
              maxLength={100}
              required
            />
          </label>

          <label>
            City
            <input
              name="city"
              value={form.city}
              onChange={update}
              required
            />
          </label>

          <label>
            State
            <input
              name="state"
              value={form.state}
              onChange={update}
              required
            />
          </label>

          <label className="wide">
            PIN code
            <input
              name="pinCode"
              value={form.pinCode}
              onChange={update}
              pattern="[0-9]{6}"
              maxLength={6}
              placeholder="6-digit PIN code"
              required
            />
          </label>

          <label className="wide">
            Identity document type
            <select
              name="documentType"
              value={form.documentType}
              onChange={update}
              required
            >
              <option value="PAN_CARD">PAN Card</option>
              <option value="PASSPORT">Passport</option>
              <option value="VOTER_ID">Voter ID</option>
              <option value="DRIVING_LICENSE">Driving Licence</option>
            </select>
          </label>

          <label className="wide">
            Document number
            <input
              name="documentNumber"
              value={form.documentNumber}
              onChange={update}
              maxLength={50}
              required
            />
          </label>

          <label className="wide">
            Upload identity proof
            <input
              type="file"
              accept=".pdf,.jpg,.jpeg,.png"
              onChange={(e) =>
                setIdentityDocument(e.target.files[0] || null)
              }
              required
            />
            <small>PDF, JPG or PNG. Maximum 5 MB.</small>
          </label>

          <label className="wide">
            Upload address proof
            <input
              type="file"
              accept=".pdf,.jpg,.jpeg,.png"
              onChange={(e) =>
                setAddressDocument(e.target.files[0] || null)
              }
              required
            />
            <small>PDF, JPG or PNG. Maximum 5 MB.</small>
          </label>

          {error && (
            <div className="notice error wide">{error}</div>
          )}

          <button
            type="submit"
            className="primary-button full wide"
            disabled={busy}
          >
            {busy ? "Submitting KYC..." : "Submit KYC"}
          </button>
        </form>
      </div>
    </div>
  );
}
