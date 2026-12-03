
import React, { useEffect, useMemo, useState } from "react";
import { Eye, XCircle, ChevronLeft, ChevronRight } from "lucide-react";

import { getAllAccounts, getAllCustomers } from "../api/admin";
import { getErrorMessage } from "../api/client";

import "./AdminDashboard.css";

const PAGE_SIZE = 10;

const formatDate = (dateValue) => {
  if (!dateValue) return "—";

  const date = new Date(dateValue);

  if (Number.isNaN(date.getTime())) return "—";

  return date.toLocaleString("en-IN", {
    dateStyle: "medium",
    timeStyle: "short",
  });
};

export default function AdminCustomers() {
  const [customers, setCustomers] = useState([]);
  const [accounts, setAccounts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [selectedCustomer, setSelectedCustomer] = useState(null);
  const [searchTerm, setSearchTerm] = useState("");
  const [currentPage, setCurrentPage] = useState(1);

  useEffect(() => {
    const loadCustomers = async () => {
      try {
        setLoading(true);
        setError("");

        const [customersData, accountsData] = await Promise.all([
          getAllCustomers(),
          getAllAccounts(),
        ]);

        setCustomers(
          Array.isArray(customersData) ? customersData : []
        );

        setAccounts(
          Array.isArray(accountsData) ? accountsData : []
        );
      } catch (err) {
        setError(getErrorMessage(err));
      } finally {
        setLoading(false);
      }
    };

    loadCustomers();
  }, []);

  const getCustomerAccounts = (customerId) => {
    return accounts.filter(
      (account) =>
        String(account.customerId) === String(customerId)
    );
  };

  const approvedCustomers = useMemo(() => {
    return customers.filter((customer) =>
      accounts.some(
        (account) =>
          String(account.customerId) === String(customer.customerId) &&
          account.status === "ACTIVE"
      )
    );
  }, [customers, accounts]);

  const filteredCustomers = useMemo(() => {
    const search = searchTerm.trim().toLowerCase();

    if (!search) {
      return approvedCustomers;
    }

    return approvedCustomers.filter((customer) => {
      const name = (customer.fullName || "").toLowerCase();
      const phone = (customer.phone || "").toLowerCase();

      return name.includes(search) || phone.includes(search);
    });
  }, [approvedCustomers, searchTerm]);

  const totalPages = Math.ceil(filteredCustomers.length / PAGE_SIZE);

  const visibleCustomers = filteredCustomers.slice(
    (currentPage - 1) * PAGE_SIZE,
    currentPage * PAGE_SIZE
  );

  const handleSearchChange = (event) => {
    setSearchTerm(event.target.value);
    setCurrentPage(1);
  };

  const handleClearSearch = () => {
    setSearchTerm("");
    setCurrentPage(1);
  };

  const handlePreviousPage = () => {
    setCurrentPage((page) => Math.max(1, page - 1));
  };

  const handleNextPage = () => {
    setCurrentPage((page) =>
      Math.min(totalPages, page + 1)
    );
  };

  if (loading) {
    return (
      <div className="admin-loading">
        <div className="admin-spinner"></div>
        <p>Loading customers...</p>
      </div>
    );
  }

  return (
    <div className="admin-dashboard admin-customers-page">
      {error && (
        <div className="admin-error">
          <XCircle size={18} />
          {error}
        </div>
      )}

      <div className="admin-page-heading">
        <div>
          <span className="section-eyebrow">
            CUSTOMER MANAGEMENT
          </span>

          <h1>Registered Customers</h1>

          <p>
            View registered customers and their associated bank accounts.
          </p>
        </div>

        <span className="record-count">
          {approvedCustomers.length} Customers
        </span>
      </div>

      <section className="data-panel">
        <div className="data-panel-heading">
          <div>
            <span className="section-eyebrow">
              CUSTOMER DIRECTORY
            </span>

            <h2>Registered Account Holders</h2>

            <p>
              Customer contact information, registration details
              and account count.
            </p>
          </div>

          <span className="record-count">
            {filteredCustomers.length} Records
          </span>
        </div>

        <div className="customer-search-container">
          <input
            type="text"
            className="customer-search-input"
            placeholder="Search by customer name or phone number..."
            value={searchTerm}
            onChange={handleSearchChange}
          />

          {searchTerm && (
            <button
              type="button"
              className="customer-search-clear"
              onClick={handleClearSearch}
            >
              Clear
            </button>
          )}
        </div>

        <div className="table-wrapper">
          <table className="admin-table">
            <thead>
              <tr>
                <th>Customer ID</th>
                <th>Customer Name</th>
                <th>Phone Number</th>
                <th>Address</th>
                <th>Bank Accounts</th>
                <th>Registration Date</th>
                <th>Details</th>
              </tr>
            </thead>

            <tbody>
              {visibleCustomers.map((customer) => {
                const customerAccounts = getCustomerAccounts(
                  customer.customerId
                );

                return (
                  <tr key={customer.customerId}>
                    <td>#{customer.customerId}</td>

                    <td className="customer-name">
                      {customer.fullName || "—"}
                    </td>

                    <td>{customer.phone || "—"}</td>

                    <td>{customer.address || "—"}</td>

                    <td>
                      <span className="record-count">
                        {customerAccounts.length}
                      </span>
                    </td>

                    <td>{formatDate(customer.createdAt)}</td>

                    <td>
                      <button
                        type="button"
                        className="application-action-btn"
                        onClick={() =>
                          setSelectedCustomer({
                            ...customer,
                            bankAccounts: customerAccounts,
                          })
                        }
                      >
                        <Eye size={15} />
                        View More
                      </button>
                    </td>
                  </tr>
                );
              })}

              {filteredCustomers.length === 0 && (
                <tr>
                  <td colSpan="7" className="empty-table">
                    {searchTerm
                      ? "No customers match your search."
                      : "No registered customers found."}
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>

        {filteredCustomers.length > 0 && (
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

      {selectedCustomer && (
        <div
          className="details-modal-overlay"
          onClick={() => setSelectedCustomer(null)}
        >
          <div
            className="details-modal"
            onClick={(event) => event.stopPropagation()}
          >
            <div className="details-modal-header">
              <div>
                <span className="section-eyebrow">
                  CUSTOMER INFORMATION
                </span>

                <h2>
                  Customer #{selectedCustomer.customerId}
                </h2>
              </div>

              <button
                type="button"
                className="details-modal-close"
                onClick={() => setSelectedCustomer(null)}
              >
                <XCircle size={20} />
              </button>
            </div>

            <div className="details-modal-content">
              {Object.entries(selectedCustomer).map(
                ([key, value]) => (
                  <div className="details-modal-item" key={key}>
                    <span>
                      {key
                        .replace(/([A-Z])/g, " $1")
                        .replace(/^./, (char) => char.toUpperCase())}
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
                onClick={() => setSelectedCustomer(null)}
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
