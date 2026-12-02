
import React, { useEffect, useState } from "react";

import {
  getPendingApplications,
  approveApplication,
  rejectApplication,
  getPendingKyc,
  verifyKyc,
  rejectKyc,
  getKycDocument,
} from "../api/admin";

import { getErrorMessage } from "../api/client";

import {
  CheckCircle,
  XCircle,
  Eye,
} from "lucide-react";

import "./AdminDashboard.css";

const formatDate = (dateValue) => {
  if (!dateValue) return "—";

  const date = new Date(dateValue);

  if (Number.isNaN(date.getTime())) return "—";

  return date.toLocaleString("en-IN", {
    dateStyle: "medium",
    timeStyle: "short",
  });
};

export default function AdminKyc() {
  const [applications, setApplications] = useState([]);
  const [pendingKyc, setPendingKyc] = useState([]);

  const [loading, setLoading] = useState(true);
  const [kycActionLoading, setKycActionLoading] = useState(false);
  const [documentLoading, setDocumentLoading] = useState(false);

  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const [selectedRecord, setSelectedRecord] = useState(null);
  const [expanded, setExpanded] = useState(false);

  const loadKycData = async () => {
    try {
      setLoading(true);
      setError("");

      const [applicationsData, kycData] = await Promise.all([
        getPendingApplications(),
        getPendingKyc(),
      ]);

      setApplications(
        Array.isArray(applicationsData) ? applicationsData : []
      );

      setPendingKyc(
        Array.isArray(kycData) ? kycData : []
      );
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadKycData();
  }, []);

  const getPendingApplicationForCustomer = (customerId) => {
    return applications.find(
      (application) =>
        String(application.customerId) === String(customerId) &&
        application.status === "PENDING"
    );
  };

  const handleVerifyKyc = async (kycId, customerId) => {
    const application =
      getPendingApplicationForCustomer(customerId);

    if (!application) {
      setError(
        "No pending account application found for this customer."
      );
      return;
    }

    const confirmed = window.confirm(
      "Verify this customer's KYC and approve their account application?"
    );

    if (!confirmed) return;

    const remarks = window.prompt(
      "Enter verification remarks (optional):"
    );

    if (remarks === null) return;

    try {
      setKycActionLoading(true);
      setError("");
      setMessage("");

      await verifyKyc(kycId, remarks.trim());

      const response = await approveApplication(
        application.applicationId
      );

      setMessage(
        response?.message ||
          "KYC verified and account application approved successfully."
      );

      await loadKycData();
    } catch (err) {
      setError(getErrorMessage(err));
      await loadKycData();
    } finally {
      setKycActionLoading(false);
    }
  };

  const handleRejectKyc = async (kycId, customerId) => {
    const application =
      getPendingApplicationForCustomer(customerId);

    if (!application) {
      setError(
        "No pending account application found for this customer."
      );
      return;
    }

    const reason = window.prompt(
      "Please enter the reason for rejecting this application:"
    );

    if (reason === null) return;

    if (!reason.trim()) {
      setError("Rejection reason cannot be empty.");
      return;
    }

    try {
      setKycActionLoading(true);
      setError("");
      setMessage("");

      await rejectKyc(kycId, reason.trim());

      const response = await rejectApplication(
        application.applicationId,
        reason.trim()
      );

      setMessage(
        response?.message ||
          "KYC and account application rejected successfully."
      );

      await loadKycData();
    } catch (err) {
      setError(getErrorMessage(err));
      await loadKycData();
    } finally {
      setKycActionLoading(false);
    }
  };

  const handleApproveApplication = async (applicationId) => {
    const confirmed = window.confirm(
      "Are you sure you want to approve this account application? KYC must be verified first."
    );

    if (!confirmed) return;

    try {
      setKycActionLoading(true);
      setError("");
      setMessage("");

      const response = await approveApplication(applicationId);

      setMessage(
        response?.message || "Account application approved successfully."
      );

      await loadKycData();
    } catch (err) {
      setError(getErrorMessage(err));
      await loadKycData();
    } finally {
      setKycActionLoading(false);
    }
  };

  const handleRejectApplication = async (applicationId) => {
    const reason = window.prompt(
      "Enter the reason for rejecting this account application:"
    );

    if (reason === null) return;

    if (!reason.trim()) {
      setError("Rejection reason cannot be empty.");
      return;
    }

    try {
      setKycActionLoading(true);
      setError("");
      setMessage("");

      const response = await rejectApplication(
        applicationId,
        reason.trim()
      );

      setMessage(
        response?.message || "Account application rejected successfully."
      );

      await loadKycData();
    } catch (err) {
      setError(getErrorMessage(err));
      await loadKycData();
    } finally {
      setKycActionLoading(false);
    }
  };

  const handleViewKycDocument = async (kycId, documentType) => {
    let documentUrl;

    try {
      setDocumentLoading(true);
      setError("");

      const documentBlob = await getKycDocument(
        kycId,
        documentType
      );

      documentUrl = URL.createObjectURL(documentBlob);

      window.open(
        documentUrl,
        "_blank",
        "noopener,noreferrer"
      );

      window.setTimeout(() => {
        URL.revokeObjectURL(documentUrl);
      }, 60000);
    } catch (err) {
      if (documentUrl) {
        URL.revokeObjectURL(documentUrl);
      }

      setError(getErrorMessage(err));
    } finally {
      setDocumentLoading(false);
    }
  };

  const visibleKyc = expanded
    ? pendingKyc
    : pendingKyc.slice(0, 5);

  if (loading) {
    return (
      <div className="admin-loading">
        <div className="admin-spinner"></div>
        <p>Loading KYC applications...</p>
      </div>
    );
  }

  return (
    <div className="admin-dashboard">
      {error && (
        <div className="admin-error">
          <XCircle size={18} />
          {error}
        </div>
      )}

      <div className="admin-page-heading">
        <div>
          <span className="section-eyebrow">
            CUSTOMER VERIFICATION
          </span>

          <h1>KYC & Account Applications</h1>

          <p>
            Review customer information and documents, then approve
            or reject account applications.
          </p>
        </div>

        <span className="record-count">
          {pendingKyc.length} Pending
        </span>
      </div>

      {message && (
        <div className="admin-success">
          <CheckCircle size={18} />
          {message}
        </div>
      )}

        <section className="data-panel">
          <div className="data-panel-heading">
            <div>
              <span className="section-eyebrow">
                ACCOUNT MANAGEMENT
              </span>
              <h2>Pending Account Applications</h2>
              <p>
                Review new bank account requests and track their KYC progress.
              </p>
            </div>

            <span className="record-count">
              {applications.length} Pending
            </span>
          </div>

          <div className="table-wrapper">
            <table className="admin-table">
              <thead>
                <tr>
                  <th>Application ID</th>
                  <th>Customer ID</th>
                  <th>Account Type</th>
                  <th>Submitted At</th>
                  <th>Status</th>
                  <th>KYC Status</th>
                  <th>Actions</th>
                </tr>
              </thead>

              <tbody>
                {applications.length > 0 ? (
                  applications.map((application) => {
                    const matchingKyc = pendingKyc.find(
                      (kyc) =>
                        String(kyc.customerId) ===
                        String(application.customerId)
                    );

                    return (
                      <tr key={application.applicationId}>
                        <td>#{application.applicationId}</td>
                        <td>#{application.customerId}</td>
                        <td>{application.accountType}</td>
                        <td>{formatDate(application.submittedAt)}</td>
                        <td>
                          <span className="status-badge pending">
                            {application.status}
                          </span>
                        </td>
                        <td>
                          {matchingKyc
                            ? "Under Review"
                            : "Awaiting KYC Review"}
                        </td>
                        <td>
                          <div className="application-actions">
                            <button
                              type="button"
                              className="application-action-btn approve-btn"
                              disabled={kycActionLoading}
                              onClick={() =>
                                handleApproveApplication(application.applicationId)
                              }
                            >
                              <CheckCircle size={15} />
                              Approve
                            </button>

                            <button
                              type="button"
                              className="application-action-btn reject-btn"
                              disabled={kycActionLoading}
                              onClick={() =>
                                handleRejectApplication(application.applicationId)
                              }
                            >
                              <XCircle size={15} />
                              Reject
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })
                ) : (
                  <tr>
                    <td colSpan="7" className="empty-table">
                      No pending account applications.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </section>

      <section className="data-panel">
        <div className="data-panel-heading">
          <div>
            <span className="section-eyebrow">
              VERIFICATION QUEUE
            </span>

            <h2>Pending KYC Reviews</h2>

            <p>
              Verify identity and address documents before approving
              the customer's account.
            </p>
          </div>

          <span className="record-count">
            {pendingKyc.length} Records
          </span>
        </div>

        <div className="table-wrapper">
          <table className="admin-table">
            <thead>
              <tr>
                <th>KYC ID</th>
                <th>Customer ID</th>
                <th>Account Type</th>
                <th>Date of Birth</th>
                <th>Occupation</th>
                <th>Location</th>
                <th>Document Type</th>
                <th>Document Number</th>
                <th>Submitted At</th>
                <th>Details</th>
                <th>Documents</th>
                <th>Actions</th>
              </tr>
            </thead>

            <tbody>
              {visibleKyc.map((kyc) => {
                const application =
                  getPendingApplicationForCustomer(
                    kyc.customerId
                  );

                return (
                  <tr key={kyc.kycId}>
                    <td>#{kyc.kycId}</td>
                    <td>#{kyc.customerId}</td>

                    <td>
                      {application?.accountType || "—"}
                    </td>

                    <td>{kyc.dateOfBirth || "—"}</td>
                    <td>{kyc.occupation || "—"}</td>

                    <td>
                      {[kyc.city, kyc.state, kyc.pinCode]
                        .filter(Boolean)
                        .join(", ") || "—"}
                    </td>

                    <td>{kyc.documentType || "—"}</td>

                    <td>
                      {kyc.documentNumber
                        ? `••••${String(
                            kyc.documentNumber
                          ).slice(-4)}`
                        : "—"}
                    </td>

                    <td>{formatDate(kyc.submittedAt)}</td>

                    <td>
                      <button
                        type="button"
                        className="application-action-btn"
                        onClick={() =>
                          setSelectedRecord({
                            title: `KYC #${kyc.kycId}`,
                            data: {
                              ...kyc,
                              accountApplication:
                                application || null,
                            },
                          })
                        }
                      >
                        <Eye size={15} />
                        View More
                      </button>
                    </td>

                    <td>
                      <div className="application-actions">
                        <button
                          type="button"
                          className="application-action-btn"
                          disabled={documentLoading}
                          onClick={() =>
                            handleViewKycDocument(
                              kyc.kycId,
                              "identity"
                            )
                          }
                        >
                          <Eye size={15} />
                          Identity
                        </button>

                        <button
                          type="button"
                          className="application-action-btn"
                          disabled={documentLoading}
                          onClick={() =>
                            handleViewKycDocument(
                              kyc.kycId,
                              "address"
                            )
                          }
                        >
                          <Eye size={15} />
                          Address
                        </button>
                      </div>
                    </td>

                    <td>
                      <div className="application-actions">
                        <button
                          type="button"
                          className="application-action-btn approve-btn"
                          disabled={
                            kycActionLoading || !application
                          }
                          onClick={() =>
                            handleVerifyKyc(
                              kyc.kycId,
                              kyc.customerId
                            )
                          }
                          title={
                            !application
                              ? "No pending application found"
                              : "Verify KYC and approve account"
                          }
                        >
                          <CheckCircle size={15} />
                          Approve
                        </button>

                        <button
                          type="button"
                          className="application-action-btn reject-btn"
                          disabled={
                            kycActionLoading || !application
                          }
                          onClick={() =>
                            handleRejectKyc(
                              kyc.kycId,
                              kyc.customerId
                            )
                          }
                          title={
                            !application
                              ? "No pending application found"
                              : "Reject KYC and account application"
                          }
                        >
                          <XCircle size={15} />
                          Reject
                        </button>
                      </div>
                    </td>
                  </tr>
                );
              })}

              {pendingKyc.length === 0 && (
                <tr>
                  <td colSpan="12" className="empty-table">
                    No pending KYC records found.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>

        {pendingKyc.length > 5 && (
          <div className="table-expand-container">
            <button
              type="button"
              className="table-expand-btn"
              onClick={() => setExpanded((previous) => !previous)}
            >
              {expanded
                ? "Show Less ↑"
                : `Show More (${pendingKyc.length - 5} more) ↓`}
            </button>
          </div>
        )}
      </section>

      {selectedRecord && (
        <div
          className="details-modal-overlay"
          onClick={() => setSelectedRecord(null)}
        >
          <div
            className="details-modal"
            onClick={(event) => event.stopPropagation()}
          >
            <div className="details-modal-header">
              <div>
                <span className="section-eyebrow">
                  COMPLETE INFORMATION
                </span>

                <h2>{selectedRecord.title}</h2>
              </div>

              <button
                type="button"
                className="details-modal-close"
                onClick={() => setSelectedRecord(null)}
              >
                <XCircle size={20} />
              </button>
            </div>

            <div className="details-modal-content">
              {Object.entries(selectedRecord.data).map(
                ([key, value]) => (
                  <div className="details-modal-item" key={key}>
                    <span>
                      {key
                        .replace(/([A-Z])/g, " $1")
                        .replace(/^./, (char) =>
                          char.toUpperCase()
                        )}
                    </span>

                    <strong>
                      {value === null ||
                      value === undefined ||
                      value === ""
                        ? "—"
                        : typeof value === "object"
                          ? JSON.stringify(value, null, 2)
                          : String(value)}
                    </strong>
                  </div>
                )
              )}
            </div>

            <div className="details-modal-footer">
              <button
                type="button"
                onClick={() => setSelectedRecord(null)}
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
