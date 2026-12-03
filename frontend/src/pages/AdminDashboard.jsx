
import React, { useEffect, useMemo, useState } from "react";

import {
  getAllAccounts,
  getAllCustomers,
  getDashboardStatistics,
  getAllTransactions,
  getAllFailedTransactions,
  getAllApplications,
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

import "./AdminDashboard.css";

const CHART_COLORS = ["#16a34a", "#dc2626", "#f59e0b", "#6366f1"];

const formatCurrency = (amount) => {
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  }).format(Number(amount) || 0);
};

const getTransactionType = (transaction) => {
  return (
    transaction.transactionType ||
    transaction.type ||
    "OTHER"
  ).toUpperCase();
};

export default function AdminDashboard() {
  const [accounts, setAccounts] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [transactions, setTransactions] = useState([]);
  const [failedTransactions, setFailedTransactions] = useState([]);
  const [statistics, setStatistics] = useState({});
  const [applications, setApplications] = useState([]);

  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState("");

  // Load overview data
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
      ] = await Promise.all([
        getAllAccounts(),
        getAllCustomers(),
        getDashboardStatistics(),
        getAllTransactions(),
        getAllFailedTransactions(),
        getAllApplications(),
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
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, []);

  // Active accounts
  const activeAccounts = useMemo(() => {
    return accounts.filter(
      (account) => account.status === "ACTIVE"
    );
  }, [accounts]);

  // Account application statistics
  const applicationStats = useMemo(() => {
    const countByStatus = (status) =>
      applications.filter(
        (application) =>
          (application.status || "").toUpperCase() === status
      ).length;

    return {
      total: applications.length,
      pending: countByStatus("PENDING"),
      underReview: countByStatus("UNDER_REVIEW"),
      approved: countByStatus("APPROVED"),
      rejected: countByStatus("REJECTED"),
    };
  }, [applications]);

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
      description: "Registered account holders",
    },
    {
      title: "Total Accounts",
      value: statistics.totalAccounts ?? accounts.length,
      icon: Wallet,
      color: "purple",
      description: "All registered bank accounts",
    },
    {
      title: "Total Bank Balance",
      value: formatCurrency(statistics.totalBalance),
      icon: Landmark,
      color: "green",
      description: "Combined account balance",
    },
    {
      title: "Total Transactions",
      value: statistics.totalTransactions ?? transactions.length,
      icon: Activity,
      color: "orange",
      description: "All banking transactions",
    },
    {
      title: "Successful Transactions",
      value:
        statistics.successfulTransactions ??
        transactions.filter((t) => t.status === "SUCCESS").length,
      icon: CheckCircle,
      color: "green",
      description: "Successfully completed",
    },
    {
      title: "Failed Transactions",
      value:
        statistics.failedTransactions ??
        failedTransactions.length,
      icon: XCircle,
      color: "red",
      description: "Transactions requiring attention",
    },
    {
      title: "Active Accounts",
      value: activeAccounts.length,
      icon: TrendingUp,
      color: "blue",
      description: "Currently active accounts",
    },
  ];

  if (loading) {
    return (
      <div className="admin-loading">
        <div className="admin-spinner"></div>
        <p>Loading banking analytics...</p>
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

      {/* PAGE HEADING */}
      <div className="admin-page-heading">
        <div>
          <span className="section-eyebrow">
            ADMINISTRATION
          </span>

          <h1>Dashboard Overview</h1>

          <p>
            Monitor your banking system performance, customers,
            accounts and transactions from one place.
          </p>
        </div>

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
      </div>

      {/* STATISTICS CARDS */}
      <section className="statistics-grid">
        {statisticCards.map((item) => {
          const Icon = item.icon;

          return (
            <div
              className={`stat-card stat-${item.color}`}
              key={item.title}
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
              </div>
            </div>
          );
        })}
      </section>

      {/* ACCOUNT APPLICATIONS OVERVIEW */}
      <section className="data-panel applications-panel">
        <div className="data-panel-heading">
          <div>
            <span className="section-eyebrow">
              APPLICATION MANAGEMENT
            </span>
            <h2>Account Applications</h2>
            <p>Overview of customer account applications and their current status.</p>
          </div>

          <span className="record-count">
            {applicationStats.total} Total Applications
          </span>
        </div>

        <div className="application-summary-grid">
          <div className="application-summary-card">
            <span>Total</span>
            <strong>{applicationStats.total}</strong>
          </div>

          <div className="application-summary-card pending-summary">
            <span>Pending</span>
            <strong>{applicationStats.pending}</strong>
          </div>

          <div className="application-summary-card review-summary">
            <span>Under Review</span>
            <strong>{applicationStats.underReview}</strong>
          </div>

          <div className="application-summary-card approved-summary">
            <span>Approved</span>
            <strong>{applicationStats.approved}</strong>
          </div>

          <div className="application-summary-card rejected-summary">
            <span>Rejected</span>
            <strong>{applicationStats.rejected}</strong>
          </div>
        </div>

        <div className="table-wrapper">
          <table className="admin-table applications-table">
            <thead>
              <tr>
                <th>Application ID</th>
                <th>Customer</th>
                <th>Email</th>
                <th>Account Type</th>
                <th>Status</th>
                <th>Submitted Date</th>
              </tr>
            </thead>

            <tbody>
              {applications.length > 0 ? (
                applications.slice(0, 8).map((application) => (
                  <tr key={application.applicationId}>
                    <td className="id-text">
                      #{application.applicationId}
                    </td>
                    <td className="customer-name">
                      {application.fullName || "N/A"}
                    </td>
                    <td>{application.email || "N/A"}</td>
                    <td>
                      <span className="type-pill">
                        {application.accountType || "N/A"}
                      </span>
                    </td>
                    <td>
                      <span
                        className={`status-pill application-status-${(
                          application.status || "unknown"
                        ).toLowerCase().replace("_", "-")}`}
                      >
                        {(application.status || "UNKNOWN").replace("_", " ")}
                      </span>
                    </td>
                    <td>
                      {application.submittedAt
                        ? new Date(application.submittedAt).toLocaleDateString("en-IN")
                        : "N/A"}
                    </td>
                  </tr>
                ))
              ) : (
                <tr>
                  <td colSpan="6" className="empty-table">
                    No account applications found.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>

        {applications.length > 8 && (
          <p className="applications-note">
            Showing the 8 most recent applications out of {applications.length}.
            View the Applications page for the complete list.
          </p>
        )}
      </section>

      {/* BANKING ANALYTICS */}
      <section className="analytics-section">
        <div className="analytics-heading">
          <div>
            <span className="section-eyebrow">
              PERFORMANCE INSIGHTS
            </span>

            <h2>Banking Analytics</h2>

            <p>
              Visual overview of transaction performance and account activity.
            </p>
          </div>
        </div>

        <div className="analytics-grid">

          {/* TRANSACTION STATUS */}
          <div className="chart-panel">
            <div className="chart-panel-heading">
              <h3>Transaction Status</h3>
              <p>Successful, failed and pending transactions</p>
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
    </div>
  );
}
