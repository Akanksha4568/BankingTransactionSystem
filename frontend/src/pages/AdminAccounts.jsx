
import React, { useEffect, useMemo, useState } from "react";
import {
  Eye,
  XCircle,
  Search,
  RotateCcw,
  ChevronLeft,
  ChevronRight,
} from "lucide-react";

import { getAllAccounts } from "../api/admin";
import { getErrorMessage } from "../api/client";

import "./AdminDashboard.css";

const PAGE_SIZE = 10;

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

const getStatusClass = (status) => {
  if (status === "ACTIVE") return "status-active";
  if (status === "INACTIVE") return "status-inactive";
  return "";
};

const formatFieldName = (key) => {
  return key
    .replace(/([A-Z])/g, " $1")
    .replace(/_/g, " ")
    .replace(/^./, (char) => char.toUpperCase());
};

export default function AdminAccounts() {
  const [accounts, setAccounts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [selectedAccount, setSelectedAccount] = useState(null);

  const [searchTerm, setSearchTerm] = useState("");
  const [accountTypeFilter, setAccountTypeFilter] = useState("ALL");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [currentPage, setCurrentPage] = useState(1);

  useEffect(() => {
    const loadAccounts = async () => {
      try {
        setLoading(true);
        setError("");

        const data = await getAllAccounts();

        setAccounts(Array.isArray(data) ? data : []);
      } catch (err) {
        setError(getErrorMessage(err));
      } finally {
        setLoading(false);
      }
    };

    loadAccounts();
  }, []);

  const accountTypes = useMemo(() => {
    const availableTypes = accounts
      .map((account) => account.accountType)
      .filter(Boolean);

    return [
      ...new Set([
        "SAVINGS",
        "CURRENT",
        ...availableTypes,
      ]),
    ].sort();
  }, [accounts]);

  const accountStatuses = useMemo(() => {
    const availableStatuses = accounts
      .map((account) => account.status)
      .filter(Boolean);

    return [
      ...new Set([
        "ACTIVE",
        "INACTIVE",
        "PENDING",
        "CLOSED",
        ...availableStatuses,
      ]),
    ].sort();
  }, [accounts]);

  const filteredAccounts = useMemo(() => {
    const search = searchTerm.trim().toLowerCase();

    return accounts.filter((account) => {
      const matchesSearch =
        !search ||
        Object.values(account).some((value) => {
          if (value === null || value === undefined) return false;

          const searchableValue =
            typeof value === "object"
              ? JSON.stringify(value)
              : String(value);

          return searchableValue.toLowerCase().includes(search);
        });

      const matchesType =
        accountTypeFilter === "ALL" ||
        account.accountType === accountTypeFilter;

      const matchesStatus =
        statusFilter === "ALL" ||
        account.status === statusFilter;

      return matchesSearch && matchesType && matchesStatus;
    });
  }, [accounts, searchTerm, accountTypeFilter, statusFilter]);

  const totalPages = Math.ceil(filteredAccounts.length / PAGE_SIZE);

  const visibleAccounts = filteredAccounts.slice(
    (currentPage - 1) * PAGE_SIZE,
    currentPage * PAGE_SIZE
  );

  const handlePreviousPage = () => {
    setCurrentPage((page) => Math.max(1, page - 1));
  };

  const handleNextPage = () => {
    setCurrentPage((page) =>
      Math.min(totalPages, page + 1)
    );
  };

  const resetFilters = () => {
    setSearchTerm("");
    setAccountTypeFilter("ALL");
    setStatusFilter("ALL");
    setCurrentPage(1);
  };

  const hasActiveFilters =
    searchTerm.trim() !== "" ||
    accountTypeFilter !== "ALL" ||
    statusFilter !== "ALL";

  if (loading) {
    return (
      <div className="admin-loading">
        <div className="admin-spinner"></div>
        <p>Loading bank accounts...</p>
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
            ACCOUNT MANAGEMENT
          </span>

          <h1>Bank Accounts</h1>

          <p>
            Monitor customer accounts, balances, account types and statuses.
          </p>
        </div>

        <span className="record-count">
          {filteredAccounts.length} of {accounts.length} Accounts
        </span>
      </div>

      <section className="data-panel">
        <div className="data-panel-heading">
          <div>
            <span className="section-eyebrow">
              ACCOUNT DIRECTORY
            </span>

            <h2>Bank Account Details</h2>

            <p>
              Search and filter accounts using account or customer information.
            </p>
          </div>

          <span className="record-count">
            {filteredAccounts.length} Records
          </span>
        </div>

        <div className="account-filter-bar">
          <div className="account-search-box">
            <Search size={18} />

            <input
              type="text"
              value={searchTerm}
              onChange={(event) => {
                setSearchTerm(event.target.value);
                setCurrentPage(1);
              }}
              placeholder="Search account number, customer ID, balance, status..."
              aria-label="Search bank accounts"
            />
          </div>

          <select
            value={accountTypeFilter}
            onChange={(event) => {
              setAccountTypeFilter(event.target.value);
              setCurrentPage(1);
            }}
            aria-label="Filter by account type"
          >
            <option value="ALL">All Account Types</option>

            {accountTypes.map((type) => (
              <option key={type} value={type}>
                {type}
              </option>
            ))}
          </select>

          <select
            value={statusFilter}
            onChange={(event) => {
              setStatusFilter(event.target.value);
              setCurrentPage(1);
            }}
            aria-label="Filter by account status"
          >
            <option value="ALL">All Statuses</option>

            {accountStatuses.map((status) => (
              <option key={status} value={status}>
                {status}
              </option>
            ))}
          </select>

          <button
            type="button"
            className="account-reset-button"
            onClick={resetFilters}
            disabled={!hasActiveFilters}
          >
            <RotateCcw size={15} />
            Reset
          </button>
        </div>

        <div className="account-filter-summary">
          Showing {filteredAccounts.length} matching accounts
        </div>

        <div className="table-wrapper">
          <table className="admin-table">
            <thead>
              <tr>
                <th>Account ID</th>
                <th>Account Number</th>
                <th>Customer ID</th>
                <th>Account Type</th>
                <th>Balance</th>
                <th>Currency</th>
                <th>Status</th>
                <th>Created At</th>
                <th>Details</th>
              </tr>
            </thead>

            <tbody>
              {visibleAccounts.map((account) => (
                <tr key={account.accountId}>
                  <td>#{account.accountId}</td>

                  <td className="account-number">
                    {account.accountNumber || "—"}
                  </td>

                  <td>#{account.customerId ?? "—"}</td>

                  <td>
                    <span className="type-pill">
                      {account.accountType || "—"}
                    </span>
                  </td>

                  <td className="balance-text">
                    {formatCurrency(account.balance)}
                  </td>

                  <td>{account.currency || "INR"}</td>

                  <td>
                    <span
                      className={`status-pill ${getStatusClass(
                        account.status
                      )}`}
                    >
                      {account.status || "UNKNOWN"}
                    </span>
                  </td>

                  <td>{formatDate(account.createdAt)}</td>

                  <td>
                    <button
                      type="button"
                      className="application-action-btn"
                      onClick={() => setSelectedAccount(account)}
                    >
                      <Eye size={15} />
                      View More
                    </button>
                  </td>
                </tr>
              ))}

              {filteredAccounts.length === 0 && (
                <tr>
                  <td colSpan="9" className="empty-table">
                    No bank accounts match your search or filters.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>

        {filteredAccounts.length > 0 && (
          <div className="table-expand-container">
            <button
              type="button"
              className="table-expand-btn"
              onClick={handlePreviousPage}
              disabled={currentPage === 1}
            >
              <ChevronLeft size={16} />
              Previous
            </button>

            <span className="record-count">
              Page {currentPage} of {totalPages}
            </span>

            <button
              type="button"
              className="table-expand-btn"
              onClick={handleNextPage}
              disabled={currentPage === totalPages}
            >
              Next
              <ChevronRight size={16} />
            </button>
          </div>
        )}
      </section>

      {selectedAccount && (
        <div
          className="details-modal-overlay"
          onClick={() => setSelectedAccount(null)}
        >
          <div
            className="details-modal"
            onClick={(event) => event.stopPropagation()}
          >
            <div className="details-modal-header">
              <div>
                <span className="section-eyebrow">
                  ACCOUNT INFORMATION
                </span>

                <h2>
                  Account #{selectedAccount.accountId}
                </h2>
              </div>

              <button
                type="button"
                className="details-modal-close"
                onClick={() => setSelectedAccount(null)}
              >
                <XCircle size={20} />
              </button>
            </div>

            <div className="details-modal-content">
              {Object.entries(selectedAccount).map(([key, value]) => (
                <div className="details-modal-item" key={key}>
                  <span>{formatFieldName(key)}</span>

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
              ))}
            </div>

            <div className="details-modal-footer">
              <button
                type="button"
                onClick={() => setSelectedAccount(null)}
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
