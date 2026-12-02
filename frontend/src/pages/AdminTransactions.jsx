
import React, { useEffect, useState } from "react";
import { Eye, XCircle, CheckCircle } from "lucide-react";

import {
  getAllTransactions,
  getAllFailedTransactions,
} from "../api/admin";

import { getErrorMessage } from "../api/client";

import "./AdminDashboard.css";

const formatCurrency = (amount) => {
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  }).format(Number(amount) || 0);
};

const formatDate = (dateValue) => {
  if (!dateValue) return "—";

  const date = new Date(dateValue);

  if (Number.isNaN(date.getTime())) return "—";

  return date.toLocaleString("en-IN", {
    dateStyle: "medium",
    timeStyle: "short",
  });
};

const getTransactionType = (transaction) => {
  return (
    transaction.transactionType ||
    transaction.type ||
    "OTHER"
  ).toUpperCase();
};

const getStatusClass = (status) => {
  if (status === "SUCCESS" || status === "ACTIVE") {
    return "status-active";
  }

  if (status === "FAILED" || status === "INACTIVE") {
    return "status-inactive";
  }

  return "";
};

const getFailureReason = (failure) => {
  return (
    failure.reason ||
    failure.failureReason ||
    failure.errorMessage ||
    failure.message ||
    "Reason not available"
  );
};

export default function AdminTransactions() {
  const [transactions, setTransactions] = useState([]);
  const [failedTransactions, setFailedTransactions] = useState([]);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const [selectedRecord, setSelectedRecord] = useState(null);
  const [expandedTransactions, setExpandedTransactions] = useState(false);
  const [expandedFailures, setExpandedFailures] = useState(false);

  useEffect(() => {
    const loadTransactions = async () => {
      try {
        setLoading(true);
        setError("");

        const [transactionsData, failedData] = await Promise.all([
          getAllTransactions(),
          getAllFailedTransactions(),
        ]);

        setTransactions(
          Array.isArray(transactionsData) ? transactionsData : []
        );

        setFailedTransactions(
          Array.isArray(failedData) ? failedData : []
        );
      } catch (err) {
        setError(getErrorMessage(err));
      } finally {
        setLoading(false);
      }
    };

    loadTransactions();
  }, []);

  const visibleTransactions = expandedTransactions
    ? transactions
    : transactions.slice(0, 5);

  const visibleFailures = expandedFailures
    ? failedTransactions
    : failedTransactions.slice(0, 5);

  if (loading) {
    return (
      <div className="admin-loading">
        <div className="admin-spinner"></div>
        <p>Loading transactions...</p>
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
            TRANSACTION MANAGEMENT
          </span>

          <h1>Transactions</h1>

          <p>
            Review banking transactions and monitor failed transactions.
          </p>
        </div>
      </div>

      {/* ALL TRANSACTIONS */}
      <section className="data-panel">
        <div className="data-panel-heading">
          <div>
            <span className="section-eyebrow">
              TRANSACTION RECORDS
            </span>

            <h2>All Transactions</h2>

            <p>
              Review successful, failed and pending banking transactions.
            </p>
          </div>

          <span className="record-count">
            {transactions.length} Transactions
          </span>
        </div>

        <div className="table-wrapper">
          <table className="admin-table">
            <thead>
              <tr>
                <th>Transaction ID</th>
                <th>Type</th>
                <th>From Account</th>
                <th>To Account</th>
                <th>Amount</th>
                <th>Status</th>
                <th>Date</th>
                <th>Details</th>
              </tr>
            </thead>

            <tbody>
              {visibleTransactions.map((transaction, index) => (
                <tr
                  key={
                    transaction.transactionId ??
                    `transaction-${index}`
                  }
                >
                  <td>
                    #{transaction.transactionId ?? "—"}
                  </td>

                  <td>{getTransactionType(transaction)}</td>

                  <td>{transaction.fromAccountId ?? "—"}</td>

                  <td>{transaction.toAccountId ?? "—"}</td>

                  <td className="balance-text">
                    {formatCurrency(transaction.amount)}
                  </td>

                  <td>
                    <span
                      className={`status-pill ${getStatusClass(
                        transaction.status
                      )}`}
                    >
                      {transaction.status || "UNKNOWN"}
                    </span>
                  </td>

                  <td>{formatDate(transaction.createdAt)}</td>

                  <td>
                    <button
                      type="button"
                      className="application-action-btn"
                      onClick={() =>
                        setSelectedRecord({
                          title: `Transaction #${transaction.transactionId}`,
                          data: transaction,
                        })
                      }
                    >
                      <Eye size={15} />
                      View More
                    </button>
                  </td>
                </tr>
              ))}

              {transactions.length === 0 && (
                <tr>
                  <td colSpan="8" className="empty-table">
                    No transactions found.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>

        {transactions.length > 5 && (
          <div className="table-expand-container">
            <button
              type="button"
              className="table-expand-btn"
              onClick={() =>
                setExpandedTransactions((previous) => !previous)
              }
            >
              {expandedTransactions
                ? "Show Less ↑"
                : `Show More (${transactions.length - 5} more) ↓`}
            </button>
          </div>
        )}
      </section>

      {/* FAILED TRANSACTIONS */}
      <section className="data-panel failed-transactions-panel">
        <div className="data-panel-heading">
          <div>
            <span className="section-eyebrow failure-eyebrow">
              TRANSACTION MONITORING
            </span>

            <h2>Failed Transactions</h2>

            <p>
              Review unsuccessful transactions and understand why they failed.
            </p>
          </div>

          <span className="failure-record-count">
            {failedTransactions.length} Failed
          </span>
        </div>

        <div className="table-wrapper">
          <table className="admin-table failure-table">
            <thead>
              <tr>
                <th>Failure ID</th>
                <th>Transaction ID</th>
                <th>Failure Reason</th>
                <th>Failure Date</th>
                <th>Details</th>
              </tr>
            </thead>

            <tbody>
              {visibleFailures.map((failure, index) => (
                <tr
                  key={
                    failure.failureId ??
                    failure.failedTransactionId ??
                    index
                  }
                >
                  <td className="failure-id">
                    #
                    {failure.failureId ??
                      failure.failedTransactionId ??
                      "—"}
                  </td>

                  <td>
                    #{failure.transactionId ?? "—"}
                  </td>

                  <td className="failure-reason">
                    {getFailureReason(failure)}
                  </td>

                  <td>
                    {formatDate(
                      failure.createdAt ||
                        failure.failedAt ||
                        failure.failureTime
                    )}
                  </td>

                  <td>
                    <button
                      type="button"
                      className="application-action-btn"
                      onClick={() =>
                        setSelectedRecord({
                          title: `Failed Transaction #${
                            failure.failureId ??
                            failure.failedTransactionId ??
                            "—"
                          }`,
                          data: failure,
                        })
                      }
                    >
                      <Eye size={15} />
                      View More
                    </button>
                  </td>
                </tr>
              ))}

              {failedTransactions.length === 0 && (
                <tr>
                  <td colSpan="5" className="empty-table">
                    <div className="no-failures">
                      <CheckCircle size={22} />
                      No failed transactions found.
                    </div>
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>

        {failedTransactions.length > 5 && (
          <div className="table-expand-container">
            <button
              type="button"
              className="table-expand-btn"
              onClick={() =>
                setExpandedFailures((previous) => !previous)
              }
            >
              {expandedFailures
                ? "Show Less ↑"
                : `Show More (${failedTransactions.length - 5} more) ↓`}
            </button>
          </div>
        )}
      </section>

      {/* DETAILS MODAL */}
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
