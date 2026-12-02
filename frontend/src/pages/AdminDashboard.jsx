
import React, { useEffect, useMemo, useState } from "react";
import { useAuth } from "../context/AuthContext";

import {
  getAllAccounts,
  getAllCustomers,
  getDashboardStatistics,
  getAllTransactions,
  getAllFailedTransactions,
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
  Users,
  Wallet,
  TrendingUp,
  Activity,
  CheckCircle,
  XCircle,
  Landmark,
  RefreshCw,
  LogOut,
  Sun,
  Moon,
  Eye,
} from "lucide-react";

import {
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  Tooltip,
  Legend,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  LineChart,
  Line,
} from "recharts";
import { useNavigate } from "react-router-dom";
import "./AdminDashboard.css";

const CHART_COLORS = ["#16a34a", "#dc2626", "#f59e0b", "#6366f1"];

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
  if (status === "SUCCESS" || status === "ACTIVE") {
    return "status-active";
  }

  if (status === "FAILED" || status === "INACTIVE") {
    return "status-inactive";
  }

  return "";
};

const getTransactionType = (transaction) => {
  return (
    transaction.transactionType ||
    transaction.type ||
    "OTHER"
  ).toUpperCase();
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

export default function AdminDashboard() {
  const { user, signOut } = useAuth();
  const navigate = useNavigate();

  const [accounts, setAccounts] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [transactions, setTransactions] = useState([]);
  const [failedTransactions, setFailedTransactions] = useState([]);
  const [statistics, setStatistics] = useState({});

  // Account application state
  const [applications, setApplications] = useState([]);

  // KYC review state
  const [pendingKyc, setPendingKyc] = useState([]);
  const [kycActionLoading, setKycActionLoading] = useState(false);
  const [kycMessage, setKycMessage] = useState("");
  const [documentLoading, setDocumentLoading] = useState(false);

  // View More modal state
  const [selectedRecord, setSelectedRecord] = useState(null);

  // Independent table expansion state
  const [expandedTables, setExpandedTables] = useState({});

  const getVisibleRecords = (sectionId, records) => {
    return expandedTables[sectionId]
      ? records
      : records.slice(0, 5);
  };

  const toggleTableExpansion = (sectionId) => {
    setExpandedTables((previous) => ({
      ...previous,
      [sectionId]: !previous[sectionId],
    }));
  };

  const renderTableExpandButton = (sectionId, records) => {
    if (records.length <= 5) return null;

    return (
      <div className="table-expand-container">
        <button
          type="button"
          className="table-expand-btn"
          onClick={() => toggleTableExpansion(sectionId)}
        >
          {expandedTables[sectionId]
            ? "Show Less ↑"
            : `Show More (${records.length - 5} more) ↓`}
        </button>
      </div>
    );
  };

  const handleViewMore = (title, record) => {
    setSelectedRecord({
      title,
      data: record,
    });
  };

  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState("");

  // Theme preference
  const [darkMode, setDarkMode] = useState(
    () => localStorage.getItem("admin-theme") === "dark"
  );

  useEffect(() => {
    localStorage.setItem(
      "admin-theme",
      darkMode ? "dark" : "light"
    );
  }, [darkMode]);

  // Find the pending application belonging to a KYC customer
  const getPendingApplicationForCustomer = (customerId) => {
    return applications.find(
      (application) =>
        String(application.customerId) === String(customerId) &&
        application.status === "PENDING"
    );
  };

  // Load dashboard data
  const loadDashboard = async (isRefresh = false) => {
    try {
      if (isRefresh) {
        setRefreshing(true);
      } else {
        setLoading(true);
      }

      setError("");

      const [
        accountsData,
        customersData,
        statisticsData,
        transactionsData,
        failedData,
        applicationsData,
        pendingKycData,
      ] = await Promise.all([
        getAllAccounts(),
        getAllCustomers(),
        getDashboardStatistics(),
        getAllTransactions(),
        getAllFailedTransactions(),
        getPendingApplications(),
        getPendingKyc(),
      ]);

      setAccounts(
        Array.isArray(accountsData) ? accountsData : []
      );

      setCustomers(
        Array.isArray(customersData) ? customersData : []
      );

      setStatistics(statisticsData || {});

      setTransactions(
        Array.isArray(transactionsData) ? transactionsData : []
      );

      setFailedTransactions(
        Array.isArray(failedData) ? failedData : []
      );

      setApplications(
        Array.isArray(applicationsData) ? applicationsData : []
      );

      setPendingKyc(
        Array.isArray(pendingKycData) ? pendingKycData : []
      );
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  // Approve KYC and its related account application
  const handleVerifyKyc = async (kycId, customerId) => {
    const application = getPendingApplicationForCustomer(customerId);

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
      setKycMessage("");
      setError("");

      await verifyKyc(kycId, remarks.trim());

      const response = await approveApplication(
        application.applicationId
      );

      setKycMessage(
        response?.message ||
          "KYC verified and account application approved successfully."
      );

      await loadDashboard(true);
    } catch (err) {
      setError(getErrorMessage(err));
      await loadDashboard(true);
    } finally {
      setKycActionLoading(false);
    }
  };

  // Reject KYC and its related account application
  const handleRejectKyc = async (kycId, customerId) => {
    const application = getPendingApplicationForCustomer(customerId);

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
      setKycMessage("");
      setError("");

      await rejectKyc(kycId, reason.trim());

      const response = await rejectApplication(
        application.applicationId,
        reason.trim()
      );

      setKycMessage(
        response?.message ||
          "KYC and account application rejected successfully."
      );

      await loadDashboard(true);
    } catch (err) {
      setError(getErrorMessage(err));
      await loadDashboard(true);
    } finally {
      setKycActionLoading(false);
    }
  };

  // View uploaded KYC document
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
      window.open(documentUrl, "_blank", "noopener,noreferrer");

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

  useEffect(() => {
    loadDashboard();
  }, []);

  const scrollToSection = (sectionId) => {
    document.getElementById(sectionId)?.scrollIntoView({
      behavior: "smooth",
      block: "start",
    });
  };

  const handleLogout = () => {
    signOut();
    navigate("/login", { replace: true });
  };

  // Calculate active accounts
  const activeAccounts = useMemo(() => {
    return accounts.filter(
      (account) => account.status === "ACTIVE"
    );
  }, [accounts]);

  // Match accounts with customers
  const customerAccountMap = useMemo(() => {
    const map = {};

    accounts.forEach((account) => {
      const customerId = account.customerId;

      if (!map[customerId]) {
        map[customerId] = [];
      }

      map[customerId].push(account);
    });

    return map;
  }, [accounts]);

  // Transaction status chart
  const statusChartData = useMemo(() => {
    const successful = transactions.filter(
      (transaction) => transaction.status === "SUCCESS"
    ).length;

    const failed = transactions.filter(
      (transaction) => transaction.status === "FAILED"
    ).length;

    const pending = transactions.filter(
      (transaction) => transaction.status === "PENDING"
    ).length;

    return [
      { name: "Successful", value: successful },
      { name: "Failed", value: failed },
      { name: "Pending", value: pending },
    ].filter((item) => item.value > 0);
  }, [transactions]);

  // Transaction type chart
  const transactionTypeData = useMemo(() => {
    const counts = {};

    transactions.forEach((transaction) => {
      const type = getTransactionType(transaction);
      counts[type] = (counts[type] || 0) + 1;
    });

    return Object.entries(counts).map(([name, value]) => ({
      name,
      value,
    }));
  }, [transactions]);

  // Account balance chart
  const accountBalanceData = useMemo(() => {
    const balances = {};

    accounts.forEach((account) => {
      const type = account.accountType || "OTHER";

      balances[type] =
        (balances[type] || 0) + Number(account.balance || 0);
    });

    return Object.entries(balances).map(([name, balance]) => ({
      name,
      balance,
    }));
  }, [accounts]);

  // Daily transaction activity chart
  const dailyTransactionData = useMemo(() => {
    const dailyCounts = {};

    transactions.forEach((transaction) => {
      if (!transaction.createdAt) return;

      const date = new Date(transaction.createdAt);

      if (Number.isNaN(date.getTime())) return;

      const dateLabel = date.toLocaleDateString("en-IN", {
        day: "2-digit",
        month: "short",
      });

      dailyCounts[dateLabel] =
        (dailyCounts[dateLabel] || 0) + 1;
    });

    return Object.entries(dailyCounts).map(([date, count]) => ({
      date,
      count,
    }));
  }, [transactions]);

  // Dashboard statistic cards
  const statisticCards = [
    {
      title: "Total Customers",
      value: statistics.totalCustomers ?? customers.length,
      icon: Users,
      color: "blue",
      target: "customers-section",
      description: "Registered account holders",
    },
    {
      title: "Total Accounts",
      value: statistics.totalAccounts ?? accounts.length,
      icon: Wallet,
      color: "purple",
      target: "accounts-section",
      description: "All registered bank accounts",
    },
    {
      title: "Total Bank Balance",
      value: formatCurrency(statistics.totalBalance),
      icon: Landmark,
      color: "green",
      target: "accounts-section",
      description: "Combined account balance",
    },
    {
      title: "Total Transactions",
      value: statistics.totalTransactions ?? transactions.length,
      icon: Activity,
      color: "orange",
      target: "transactions-section",
      description: "All banking transactions",
    },
    {
      title: "Successful Transactions",
      value:
        statistics.successfulTransactions ??
        transactions.filter((t) => t.status === "SUCCESS").length,
      icon: CheckCircle,
      color: "green",
      target: "transactions-section",
      description: "Successfully completed",
    },
    {
      title: "Failed Transactions",
      value:
        statistics.failedTransactions ??
        transactions.filter((t) => t.status === "FAILED").length,
      icon: XCircle,
      color: "red",
      target: "failed-transactions-section",
      description: "Transactions requiring attention",
    },
    {
      title: "Active Accounts",
      value: activeAccounts.length,
      icon: TrendingUp,
      color: "blue",
      target: "accounts-section",
      description: "Currently active accounts",
    },
  ];

  if (loading) {
    return (
      <div className="admin-loading">
        <div className="admin-spinner"></div>
        <p>Loading admin dashboard...</p>
      </div>
    );
  }

  return (
    <div
      className={`admin-dashboard ${
        darkMode ? "dark-mode" : "light-mode"
      }`}
    >
      {/* HEADER */}
      <header className="admin-header">
        <div className="admin-brand">
          <div className="brand-icon">
            <Landmark size={25} />
          </div>

          <div>
            <h2>Banking Admin</h2>
            <span>Management Dashboard</span>
          </div>
        </div>

        <div className="admin-header-right">
          <span className="admin-welcome">
            Welcome, {user?.username || "Admin"}
          </span>

          <button
            type="button"
            className="theme-toggle-button"
            onClick={() => setDarkMode((previous) => !previous)}
          >
            {darkMode ? <Sun size={18} /> : <Moon size={18} />}
            {darkMode ? "Light Mode" : "Dark Mode"}
          </button>

          <button
            type="button"
            className="admin-refresh-button"
            onClick={() => loadDashboard(true)}
            disabled={refreshing}
          >
            <RefreshCw
              size={17}
              className={refreshing ? "spin-icon" : ""}
            />
            {refreshing ? "Refreshing..." : "Refresh"}
          </button>

          <button
            type="button"
            className="admin-logout-button"
            onClick={handleLogout}
          >
            <LogOut size={17} />
            Logout
          </button>
        </div>
      </header>

      <main className="admin-main">
        {error && (
          <div className="admin-error">
            <XCircle size={18} />
            {error}
          </div>
        )}

        {/* PAGE HEADING */}
        <div className="admin-page-heading">
          <div>
            <span className="section-eyebrow">
              ADMINISTRATION
            </span>

            <h1>Dashboard Overview</h1>

            <p>
              Monitor your banking system, customers, accounts
              and transactions from one place.
            </p>
          </div>

          <div className="live-indicator">
            <span></span>
            Dashboard Overview
          </div>
        </div>

        {/* SINGLE KYC AND ACCOUNT APPLICATION REVIEW TABLE */}
        <section className="data-panel" id="kyc-section">
          <div className="data-panel-heading">
            <div>
              <span className="section-eyebrow">
                CUSTOMER VERIFICATION
              </span>

              <h2>Pending KYC & Account Applications</h2>

              <p>
                Review customer information and documents, then approve
                or reject the related account application.
              </p>
            </div>

            <span className="record-count">
              {pendingKyc.length} Pending
            </span>
          </div>

          {kycMessage && (
            <div className="admin-success">
              <CheckCircle size={18} />
              {kycMessage}
            </div>
          )}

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
                {getVisibleRecords("kyc", pendingKyc).map((kyc) => {
                  const application =
                    getPendingApplicationForCustomer(kyc.customerId);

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
                          ? `••••${String(kyc.documentNumber).slice(-4)}`
                          : "—"}
                      </td>

                      <td>{formatDate(kyc.submittedAt)}</td>

                      <td>
                        <button
                          type="button"
                          className="application-action-btn"
                          onClick={() =>
                            handleViewMore(`KYC #${kyc.kycId}`, {
                              ...kyc,
                              accountApplication: application || null,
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
                                ? "No pending application found for this customer"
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
                                ? "No pending application found for this customer"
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

          {renderTableExpandButton("kyc", pendingKyc)}
        </section>

        {/* STATISTICS CARDS */}
        <section className="statistics-grid">
          {statisticCards.map((item) => {
            const Icon = item.icon;

            return (
              <button
                type="button"
                className={`stat-card stat-${item.color} clickable-stat-card`}
                key={item.title}
                onClick={() => scrollToSection(item.target)}
                title={`View ${item.title}`}
              >
                <div className="stat-card-top">
                  <div>
                    <p className="stat-label">{item.title}</p>
                    <h2>{item.value}</h2>
                  </div>

                  <div className="stat-icon">
                    <Icon size={24} />
                  </div>
                </div>

                <div className="stat-card-bottom">
                  <span>{item.description}</span>
                  <span className="stat-view-link">
                    View details →
                  </span>
                </div>
              </button>
            );
          })}
        </section>

        {/* ANALYTICS */}
        <section className="analytics-section">
          <div className="analytics-heading">
            <div>
              <span className="section-eyebrow">
                PERFORMANCE INSIGHTS
              </span>

              <h2>Banking Analytics</h2>

              <p>
                Visual overview of transactions and account activity.
              </p>
            </div>
          </div>

          <div className="analytics-grid">
            {/* TRANSACTION STATUS */}
            <div className="chart-panel">
              <div className="chart-panel-heading">
                <h3>Transaction Status</h3>
                <p>Success, failed and pending transactions</p>
              </div>

              {statusChartData.length > 0 ? (
                <ResponsiveContainer width="100%" height={280}>
                  <PieChart>
                    <Pie
                      data={statusChartData}
                      dataKey="value"
                      nameKey="name"
                      cx="50%"
                      cy="50%"
                      innerRadius={65}
                      outerRadius={95}
                      paddingAngle={5}
                      label
                    >
                      {statusChartData.map((entry, index) => (
                        <Cell
                          key={entry.name}
                          fill={
                            CHART_COLORS[
                              index % CHART_COLORS.length
                            ]
                          }
                        />
                      ))}
                    </Pie>

                    <Tooltip />
                    <Legend />
                  </PieChart>
                </ResponsiveContainer>
              ) : (
                <div className="chart-empty">
                  No transaction data available.
                </div>
              )}
            </div>

            {/* TRANSACTION TYPES */}
            <div className="chart-panel">
              <div className="chart-panel-heading">
                <h3>Transaction Categories</h3>
                <p>Breakdown by transaction type</p>
              </div>

              {transactionTypeData.length > 0 ? (
                <ResponsiveContainer width="100%" height={280}>
                  <BarChart data={transactionTypeData}>
                    <CartesianGrid
                      strokeDasharray="3 3"
                      vertical={false}
                    />
                    <XAxis dataKey="name" />
                    <YAxis allowDecimals={false} />
                    <Tooltip />
                    <Bar
                      dataKey="value"
                      fill="#6366f1"
                      radius={[8, 8, 0, 0]}
                    />
                  </BarChart>
                </ResponsiveContainer>
              ) : (
                <div className="chart-empty">
                  No transaction categories available.
                </div>
              )}
            </div>

            {/* ACCOUNT BALANCE */}
            <div className="chart-panel">
              <div className="chart-panel-heading">
                <h3>Account Balance</h3>
                <p>Total balance by account type</p>
              </div>

              {accountBalanceData.length > 0 ? (
                <ResponsiveContainer width="100%" height={280}>
                  <BarChart data={accountBalanceData}>
                    <CartesianGrid
                      strokeDasharray="3 3"
                      vertical={false}
                    />
                    <XAxis dataKey="name" />
                    <YAxis />
                    <Tooltip
                      formatter={(value) => formatCurrency(value)}
                    />
                    <Bar
                      dataKey="balance"
                      fill="#0d9488"
                      radius={[8, 8, 0, 0]}
                    />
                  </BarChart>
                </ResponsiveContainer>
              ) : (
                <div className="chart-empty">
                  No account balance data available.
                </div>
              )}
            </div>

            {/* DAILY ACTIVITY */}
            <div className="chart-panel">
              <div className="chart-panel-heading">
                <h3>Daily Transaction Activity</h3>
                <p>Transactions recorded by date</p>
              </div>

              {dailyTransactionData.length > 0 ? (
                <ResponsiveContainer width="100%" height={280}>
                  <LineChart data={dailyTransactionData}>
                    <CartesianGrid
                      strokeDasharray="3 3"
                      vertical={false}
                    />
                    <XAxis dataKey="date" />
                    <YAxis allowDecimals={false} />
                    <Tooltip />
                    <Line
                      type="monotone"
                      dataKey="count"
                      stroke="#8b5cf6"
                      strokeWidth={3}
                      dot={{ r: 5 }}
                      activeDot={{ r: 8 }}
                    />
                  </LineChart>
                </ResponsiveContainer>
              ) : (
                <div className="chart-empty">
                  No daily activity available.
                </div>
              )}
            </div>
          </div>
        </section>

        {/* REGISTERED CUSTOMERS */}
        <section className="data-panel" id="customers-section">
          <div className="data-panel-heading">
            <div>
              <span className="section-eyebrow">
                CUSTOMER MANAGEMENT
              </span>

              <h2>Registered Account Holders</h2>

              <p>
                View registered customers and their banking details.
              </p>
            </div>

            <span className="record-count">
              {customers.length} Customers
            </span>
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
                {getVisibleRecords("customers", customers).map(
                  (customer) => {
                    const customerAccounts =
                      customerAccountMap[customer.customerId] || [];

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
                              handleViewMore(
                                `Customer #${customer.customerId}`,
                                {
                                  ...customer,
                                  bankAccounts: customerAccounts,
                                }
                              )
                            }
                          >
                            <Eye size={15} />
                            View More
                          </button>
                        </td>
                      </tr>
                    );
                  }
                )}

                {customers.length === 0 && (
                  <tr>
                    <td colSpan="7" className="empty-table">
                      No registered customers found.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>

          {renderTableExpandButton("customers", customers)}
        </section>

        {/* BANK ACCOUNTS */}
        <section className="data-panel" id="accounts-section">
          <div className="data-panel-heading">
            <div>
              <span className="section-eyebrow">
                ACCOUNT MANAGEMENT
              </span>

              <h2>Bank Account Details</h2>

              <p>
                Monitor customer accounts, balances and account status.
              </p>
            </div>

            <span className="record-count">
              {accounts.length} Accounts
            </span>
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
                {getVisibleRecords("accounts", accounts).map(
                  (account) => (
                    <tr key={account.accountId}>
                      <td>#{account.accountId}</td>

                      <td className="account-number">
                        {account.accountNumber}
                      </td>

                      <td>#{account.customerId}</td>

                      <td>
                        <span className="type-pill">
                          {account.accountType}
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
                          {account.status}
                        </span>
                      </td>

                      <td>{formatDate(account.createdAt)}</td>

                      <td>
                        <button
                          type="button"
                          className="application-action-btn"
                          onClick={() =>
                            handleViewMore(
                              `Account #${account.accountId}`,
                              account
                            )
                          }
                        >
                          <Eye size={15} />
                          View More
                        </button>
                      </td>
                    </tr>
                  )
                )}

                {accounts.length === 0 && (
                  <tr>
                    <td colSpan="9" className="empty-table">
                      No bank accounts found.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>

          {renderTableExpandButton("accounts", accounts)}
        </section>

        {/* ALL TRANSACTIONS */}
        <section className="data-panel" id="transactions-section">
          <div className="data-panel-heading">
            <div>
              <span className="section-eyebrow">
                TRANSACTION MANAGEMENT
              </span>

              <h2>All Transactions</h2>

              <p>
                Review all successful and unsuccessful banking transactions.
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
                {getVisibleRecords("transactions", transactions).map(
                  (transaction, index) => (
                    <tr
                      key={
                        transaction.transactionId ??
                        `transaction-${index}`
                      }
                    >
                      <td>#{transaction.transactionId ?? "—"}</td>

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
                            handleViewMore(
                              `Transaction #${transaction.transactionId}`,
                              transaction
                            )
                          }
                        >
                          <Eye size={15} />
                          View More
                        </button>
                      </td>
                    </tr>
                  )
                )}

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

          {renderTableExpandButton("transactions", transactions)}
        </section>

        {/* FAILED TRANSACTIONS */}
        <section
          className="data-panel failed-transactions-panel"
          id="failed-transactions-section"
        >
          <div className="data-panel-heading">
            <div>
              <span className="section-eyebrow failure-eyebrow">
                TRANSACTION MONITORING
              </span>

              <h2>Failed Transactions</h2>

              <p>
                Review failed transactions and understand why they failed.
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
                {getVisibleRecords(
                  "failedTransactions",
                  failedTransactions
                ).map((failure, index) => (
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

                    <td>#{failure.transactionId ?? "—"}</td>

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
                          handleViewMore(
                            `Failed Transaction #${
                              failure.failureId ??
                              failure.failedTransactionId ??
                              "—"
                            }`,
                            failure
                          )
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

          {renderTableExpandButton(
            "failedTransactions",
            failedTransactions
          )}
        </section>

        {/* FOOTER */}
        <footer className="admin-footer">
          <p>
            Banking Transaction System | Admin Management Portal
          </p>
        </footer>

        {/* VIEW MORE DETAILS MODAL */}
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
      </main>
    </div>
  );
}
