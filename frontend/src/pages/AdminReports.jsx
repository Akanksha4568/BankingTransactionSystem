
import React, { useEffect, useState } from "react";
import {
  Search,
  RefreshCw,
  XCircle,
  FileText,
} from "lucide-react";

import {
  getTopAccountsByTransactionVolume,
  getFailedTransactionsByReason,
  getDailyTransactionAmountByType,
  getAccountsOverTransactionThreshold,
  getCustomerTransactionHistory,
} from "../api/admin";

import { getErrorMessage } from "../api/client";
import "./AdminDashboard.css";

const reports = [
  { id: "top", title: "Top 10 Accounts", number: "01" },
  { id: "failed", title: "Failed Transactions", number: "02" },
  { id: "daily", title: "Daily Transactions", number: "03" },
  { id: "threshold", title: "Threshold Accounts", number: "04" },
  { id: "history", title: "Customer History", number: "05" },
];

const getRows = (data) => {
  if (Array.isArray(data)) return data;

  if (data && typeof data === "object") {
    const possibleArrays = [
      "content",
      "data",
      "results",
      "records",
      "accounts",
      "transactions",
      "report",
    ];

    for (const key of possibleArrays) {
      if (Array.isArray(data[key])) {
        return data[key];
      }
    }

    return [data];
  }

  return [];
};

const formatValue = (value) => {
  if (value === null || value === undefined || value === "") {
    return "—";
  }

  if (typeof value === "object") {
    return JSON.stringify(value);
  }

  return String(value);
};

const formatColumnName = (key) => {
  return key
    .replace(/([A-Z])/g, " $1")
    .replace(/_/g, " ")
    .replace(/^./, (char) => char.toUpperCase());
};

function ReportTable({ rows, emptyMessage }) {
  if (!rows || rows.length === 0) {
    return (
      <div className="report-empty">
        <FileText size={22} />
        <p>{emptyMessage}</p>
      </div>
    );
  }

  const columns = Array.from(
    new Set(rows.flatMap((row) => Object.keys(row || {})))
  );

  return (
    <div className="table-wrapper">
      <table className="admin-table">
        <thead>
          <tr>
            {columns.map((column) => (
              <th key={column}>{formatColumnName(column)}</th>
            ))}
          </tr>
        </thead>

        <tbody>
          {rows.map((row, index) => (
            <tr
              key={
                row.id ??
                row.accountId ??
                row.transactionId ??
                index
              }
            >
              {columns.map((column) => (
                <td key={column}>{formatValue(row[column])}</td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function ReportSection({
  eyebrow,
  title,
  description,
  rows,
  emptyMessage,
}) {
  return (
    <section className="data-panel report-panel">
      <div className="data-panel-heading">
        <div>
          <span className="section-eyebrow">{eyebrow}</span>
          <h2>{title}</h2>
          <p>{description}</p>
        </div>

        <span className="record-count">{rows.length} Records</span>
      </div>

      <ReportTable rows={rows} emptyMessage={emptyMessage} />
    </section>
  );
}

export default function AdminReports() {
  const [activeReport, setActiveReport] = useState("top");

  const [topAccounts, setTopAccounts] = useState([]);
  const [failedByReason, setFailedByReason] = useState([]);
  const [dailyAmounts, setDailyAmounts] = useState([]);
  const [thresholdAccounts, setThresholdAccounts] = useState([]);
  const [customerHistory, setCustomerHistory] = useState([]);

  const [threshold, setThreshold] = useState("5");
  const [customerId, setCustomerId] = useState("");

  const [loading, setLoading] = useState(true);
  const [thresholdLoading, setThresholdLoading] = useState(false);
  const [historyLoading, setHistoryLoading] = useState(false);

  const [error, setError] = useState("");
  const [historyMessage, setHistoryMessage] = useState("");

  const loadMainReports = async () => {
    try {
      setLoading(true);
      setError("");

      const [
        topAccountsData,
        failedData,
        dailyData,
      ] = await Promise.all([
        getTopAccountsByTransactionVolume(),
        getFailedTransactionsByReason(),
        getDailyTransactionAmountByType(),
      ]);

      setTopAccounts(getRows(topAccountsData));
      setFailedByReason(getRows(failedData));
      setDailyAmounts(getRows(dailyData));
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadMainReports();
  }, []);

  const loadThresholdReport = async () => {
    const parsedThreshold = Number(threshold);

    if (!Number.isInteger(parsedThreshold) || parsedThreshold < 1) {
      setError("Please enter a valid positive transaction threshold.");
      return;
    }

    try {
      setThresholdLoading(true);
      setError("");

      const data = await getAccountsOverTransactionThreshold(
        parsedThreshold
      );

      setThresholdAccounts(getRows(data));
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setThresholdLoading(false);
    }
  };

  const loadCustomerHistory = async () => {
    const parsedCustomerId = Number(customerId);

    if (!Number.isInteger(parsedCustomerId) || parsedCustomerId < 1) {
      setHistoryMessage("Enter a valid customer ID.");
      return;
    }

    try {
      setHistoryLoading(true);
      setHistoryMessage("");

      const data = await getCustomerTransactionHistory(parsedCustomerId);
      const rows = getRows(data);

      setCustomerHistory(rows);

      if (rows.length === 0) {
        setHistoryMessage("No transactions found for this customer.");
      }
    } catch (err) {
      setCustomerHistory([]);
      setHistoryMessage(getErrorMessage(err));
    } finally {
      setHistoryLoading(false);
    }
  };

  if (loading) {
    return (
      <div className="admin-loading">
        <div className="admin-spinner"></div>
        <p>Loading assessment reports...</p>
      </div>
    );
  }

  const selectedReport = reports.find(
    (report) => report.id === activeReport
  );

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
          <span className="section-eyebrow">BANKING ANALYTICS</span>
          <h1>Assessment Reports</h1>
          <p>
            Select a report from the navigation bar to view detailed banking
            information.
          </p>
        </div>

        <button
          type="button"
          className="admin-refresh-button"
          onClick={loadMainReports}
        >
          <RefreshCw size={16} />
          Refresh Reports
        </button>
      </div>

      {/* REPORT NAVIGATION BAR */}
      <nav className="report-tabs" aria-label="Assessment reports">
        {reports.map((report) => (
          <button
            type="button"
            key={report.id}
            className={`report-tab ${
              activeReport === report.id ? "active" : ""
            }`}
            onClick={() => {
              setActiveReport(report.id);
              setError("");
              setHistoryMessage("");
            }}
          >
            {report.title}
          </button>
        ))}
      </nav>

      {/* SELECTED REPORT */}
      <div className="selected-report-container">
        <div className="selected-report-heading">
          <span className="section-eyebrow">
            REPORT {selectedReport.number}
          </span>
        </div>

        {activeReport === "top" && (
          <ReportSection
            eyebrow="REPORT 01"
            title="Top 10 Accounts by Transaction Volume"
            description="Accounts ranked by the number of transactions performed."
            rows={topAccounts}
            emptyMessage="No account transaction data available."
          />
        )}

        {activeReport === "failed" && (
          <ReportSection
            eyebrow="REPORT 02"
            title="Failed Transactions by Reason"
            description="Breakdown of unsuccessful transactions grouped by failure reason."
            rows={failedByReason}
            emptyMessage="No failed transaction data available."
          />
        )}

        {activeReport === "daily" && (
          <ReportSection
            eyebrow="REPORT 03"
            title="Daily Transaction Amount by Type"
            description="Daily transaction amounts grouped by transaction type."
            rows={dailyAmounts}
            emptyMessage="No daily transaction data available."
          />
        )}

        {activeReport === "threshold" && (
          <section className="data-panel report-panel">
            <div className="data-panel-heading">
              <div>
                <span className="section-eyebrow">REPORT 04</span>
                <h2>Accounts Over Transaction Threshold</h2>
                <p>
                  Find accounts whose transaction count exceeds the selected
                  threshold.
                </p>
              </div>
            </div>

            <div className="report-filter">
              <label htmlFor="transaction-threshold">
                Minimum transaction threshold
              </label>

              <input
                id="transaction-threshold"
                type="number"
                min="1"
                value={threshold}
                onChange={(event) => setThreshold(event.target.value)}
                placeholder="Enter threshold"
              />

              <button
                type="button"
                className="admin-refresh-button"
                onClick={loadThresholdReport}
                disabled={thresholdLoading}
              >
                <Search size={16} />
                {thresholdLoading ? "Generating..." : "Generate Report"}
              </button>
            </div>

            <ReportTable
              rows={thresholdAccounts}
              emptyMessage="Enter a threshold and generate this report."
            />
          </section>
        )}

        {activeReport === "history" && (
          <section className="data-panel report-panel">
            <div className="data-panel-heading">
              <div>
                <span className="section-eyebrow">REPORT 05</span>
                <h2>Customer Transaction History</h2>
                <p>
                  Retrieve transaction records for an individual customer.
                </p>
              </div>
            </div>

            <div className="report-filter">
              <label htmlFor="report-customer-id">Customer ID</label>

              <input
                id="report-customer-id"
                type="number"
                min="1"
                value={customerId}
                onChange={(event) => setCustomerId(event.target.value)}
                placeholder="Enter customer ID"
              />

              <button
                type="button"
                className="admin-refresh-button"
                onClick={loadCustomerHistory}
                disabled={historyLoading}
              >
                <Search size={16} />
                {historyLoading ? "Searching..." : "Search History"}
              </button>
            </div>

            {historyMessage && (
              <div className="report-message">{historyMessage}</div>
            )}

            <ReportTable
              rows={customerHistory}
              emptyMessage="Enter a customer ID to view transaction history."
            />
          </section>
        )}
      </div>
    </div>
  );
}
