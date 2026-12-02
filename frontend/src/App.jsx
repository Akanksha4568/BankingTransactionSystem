
import React from "react";
import { Navigate, Route, Routes } from "react-router-dom";

import Layout from "./components/Layout";
import AdminLayout from "./components/AdminLayout";
import ProtectedRoute from "./components/ProtectedRoute";

import Login from "./pages/Login";
import Register from "./pages/Register";
import Dashboard from "./pages/Dashboard";
import AdminDashboard from "./pages/AdminDashboard";
import AdminKyc from "./pages/AdminKyc";
import AdminCustomers from "./pages/AdminCustomers";
import AdminAccounts from "./pages/AdminAccounts";
import AdminTransactions from "./pages/AdminTransactions";
import AdminReports from "./pages/AdminReports";

import TransactionHistory from "./pages/TransactionHistory";
import AddAccount from "./pages/AddAccount";
import SetupPassword from "./pages/SetupPassword";

import TransactionForm from "./components/TransactionForm";

import SubmitKyc from "./pages/SubmitKyc";
import ChangeTemporaryPassword from "./pages/ChangeTemporaryPassword";

import {
  depositRequest,
  withdrawRequest,
  transferRequest
} from "./api/transactions";

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />

      <Route
        path="/change-temporary-password"
        element={
          <ProtectedRoute allowTemporaryPassword={true}>
            <ChangeTemporaryPassword />
          </ProtectedRoute>
        }
      />

      <Route path="/register" element={<Register />} />
      <Route path="/setup-password" element={<SetupPassword />} />
      <Route path="/submit-kyc" element={<SubmitKyc />} />

      {/* Admin Portal */}
      <Route
        path="/admin"
        element={
          <ProtectedRoute allowedRoles={["ADMIN"]}>
            <AdminLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<AdminDashboard />} />
        <Route path="kyc" element={<AdminKyc />} />
        <Route path="customers" element={<AdminCustomers />} />
        <Route path="accounts" element={<AdminAccounts />} />
        <Route path="transactions" element={<AdminTransactions />} />
        <Route path="reports" element={<AdminReports />} />
      </Route>

      {/* User Portal */}
      <Route
        path="/"
        element={
          <ProtectedRoute allowedRoles={["USER"]}>
            <Layout />
          </ProtectedRoute>
        }
      >
        <Route index element={<Dashboard />} />
        <Route path="accounts" element={<AddAccount />} />

        <Route
          path="deposit"
          element={
            <TransactionForm kind="deposit" submit={depositRequest} />
          }
        />

        <Route
          path="withdraw"
          element={
            <TransactionForm kind="withdraw" submit={withdrawRequest} />
          }
        />

        <Route
          path="transfer"
          element={
            <TransactionForm kind="transfer" submit={transferRequest} />
          }
        />

        <Route path="history" element={<TransactionHistory />} />
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
