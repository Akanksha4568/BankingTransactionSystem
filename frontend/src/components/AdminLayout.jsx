
import React, { useState } from "react";
import { NavLink, Outlet, useNavigate } from "react-router-dom";
import {
  Activity,
  Users,
  Wallet,
  LayoutDashboard,
  LogOut,
  Menu,
  X,
  FileText,
  ShieldCheck,
  CreditCard,
} from "lucide-react";

import { useAuth } from "../context/AuthContext";

const links = [
  { to: "/admin", label: "Overview", icon: LayoutDashboard, end: true },
  { to: "/admin/kyc", label: "KYC & Applications", icon: ShieldCheck },
  { to: "/admin/customers", label: "Customers", icon: Users },
  { to: "/admin/accounts", label: "Accounts", icon: Wallet },
  { to: "/admin/transactions", label: "Transactions", icon: Activity },
  { to: "/admin/reports", label: "Assessment Reports", icon: FileText },
];

export default function AdminLayout() {
  const { user, signOut } = useAuth();
  const navigate = useNavigate();

  const [open, setOpen] = useState(false);

  const logout = () => {
    signOut();
    navigate("/login");
  };

  return (
    <div className="app-shell admin-theme-light">
      <aside className={`sidebar ${open ? "sidebar-open" : ""}`}>
        <div className="brand">
          <span className="brand-mark">
            <CreditCard size={21} />
          </span>

          <span>
            Northstar<span className="brand-light">Bank</span>
          </span>

          <button
            className="mobile-close"
            onClick={() => setOpen(false)}
            aria-label="Close menu"
          >
            <X />
          </button>
        </div>

        <div className="nav-caption">ADMIN WORKSPACE</div>

        <nav>
          {links.map(({ to, label, icon: Icon, end }) => (
            <NavLink
              key={to}
              to={to}
              end={end}
              onClick={() => setOpen(false)}
              className={({ isActive }) =>
                `nav-link ${isActive ? "active" : ""}`
              }
            >
              <Icon size={18} />
              {label}
            </NavLink>
          ))}
        </nav>

        <div className="sidebar-bottom">
          <div className="support-card">
            <div className="support-dot" />
            <div>
              <strong>Administration</strong>
              <small>Secure banking operations</small>
            </div>
          </div>

          <button className="nav-link logout" onClick={logout}>
            <LogOut size={18} />
            Sign out
          </button>
        </div>
      </aside>

      {open && (
        <button
          className="scrim"
          aria-label="Close menu"
          onClick={() => setOpen(false)}
        />
      )}

      <main className="main-area">
        <header className="topbar">
          <button
            className="mobile-menu"
            onClick={() => setOpen(true)}
            aria-label="Open menu"
          >
            <Menu />
          </button>

          <div>
            <span className="eyebrow">ADMINISTRATION</span>
            <strong>
              Welcome back, {user?.username || "Admin"}
            </strong>
          </div>

          <div className="topbar-actions">
            <div className="profile">
              <div className="avatar">
                {(user?.username || "A").slice(0, 1).toUpperCase()}
              </div>

              <div>
                <strong>{user?.username || "Admin"}</strong>
                <small>{user?.role || "ADMIN"}</small>
              </div>
            </div>
          </div>
        </header>

        <div className="page-content">
          <Outlet />
        </div>

        <footer className="footer">
          © {new Date().getFullYear()} Northstar Bank
          <span>Secure • Simple • Reliable</span>
        </footer>
      </main>
    </div>
  );
}
