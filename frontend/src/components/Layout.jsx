
import React, { useEffect, useState } from "react";
import { NavLink, Outlet, useNavigate } from "react-router-dom";
import {
  Activity,
  ArrowDownToLine,
  ArrowLeftRight,
  ArrowUpFromLine,
  LayoutDashboard,
  LogOut,
  Menu,
  Wallet,
  X,
  Sun,
  Moon,
} from "lucide-react";

import { useAuth } from "../context/AuthContext";

import {
  getOnboardingStatus,
  setupTransactionPin,
  submitApplicationAfterPin,
} from "../api/transactions";

const links = [
  { to: "/", label: "Overview", icon: LayoutDashboard, end: true },
  { to: "/deposit", label: "Deposit", icon: ArrowDownToLine },
  { to: "/withdraw", label: "Withdraw", icon: ArrowUpFromLine },
  { to: "/transfer", label: "Transfer", icon: ArrowLeftRight },
  { to: "/history", label: "Transactions", icon: Activity },
];

export default function Layout() {
  const { user, signOut } = useAuth();
  const navigate = useNavigate();

  const [open, setOpen] = useState(false);

  const [darkMode, setDarkMode] = useState(
    () => localStorage.getItem("northstar-theme") === "dark"
  );

  const [onboardingStatus, setOnboardingStatus] = useState(null);
  const [onboardingLoading, setOnboardingLoading] = useState(true);

  const [pinValue, setPinValue] = useState("");
  const [confirmPinValue, setConfirmPinValue] = useState("");
  const [pinError, setPinError] = useState("");
  const [pinSubmitting, setPinSubmitting] = useState(false);

  useEffect(() => {
    localStorage.setItem(
      "northstar-theme",
      darkMode ? "dark" : "light"
    );
  }, [darkMode]);

  useEffect(() => {
    let mounted = true;

    const loadOnboardingStatus = async () => {
      try {
        const status = await getOnboardingStatus();

        if (mounted) {
          setOnboardingStatus(status);
        }
      } catch (error) {
        console.error("Could not load onboarding status:", error);
      } finally {
        if (mounted) {
          setOnboardingLoading(false);
        }
      }
    };

    if (user?.role === "USER") {
      loadOnboardingStatus();
    } else {
      setOnboardingLoading(false);
    }

    return () => {
      mounted = false;
    };
  }, [user?.userId, user?.role]);

  const toggleTheme = () => {
    setDarkMode((previous) => !previous);
  };

  const logout = () => {
    signOut();
    navigate("/login");
  };

  const handlePinSubmit = async (event) => {
    event.preventDefault();
    setPinError("");

    if (!/^\d{4}$/.test(pinValue)) {
      setPinError("Transaction PIN must contain exactly 4 digits.");
      return;
    }

    const pinAlreadyConfigured =
      onboardingStatus?.pinConfigured === true;

    if (!pinAlreadyConfigured && pinValue !== confirmPinValue) {
      setPinError("PIN and confirmation PIN do not match.");
      return;
    }

    try {
      setPinSubmitting(true);

      // Create the PIN only if it does not already exist.
      if (!pinAlreadyConfigured) {
        await setupTransactionPin(pinValue, confirmPinValue);

        setOnboardingStatus((previous) => ({
          ...previous,
          pinConfigured: true,
        }));
      }

      // Automatically submit the account application.
      const response = await submitApplicationAfterPin(pinValue);

      setOnboardingStatus((previous) => ({
        ...previous,
        pinConfigured: true,
        accountApplicationSubmitted: true,
      }));

      setPinValue("");
      setConfirmPinValue("");

      window.alert(
        response?.message ||
        "Your account application has been submitted successfully."
      );

    } catch (error) {
      setPinError(
        error.response?.data?.message ||
        "Something went wrong. Please try again."
      );

      // Refresh status in case PIN creation succeeded but submission failed.
      try {
        const updatedStatus = await getOnboardingStatus();
        setOnboardingStatus(updatedStatus);
      } catch (refreshError) {
        console.error("Could not refresh onboarding status:", refreshError);
      }

      setPinValue("");
      setConfirmPinValue("");

    } finally {
      setPinSubmitting(false);
    }
  };

  const needsPinSetup =
    !onboardingLoading &&
    onboardingStatus?.kycVerified === true &&
    onboardingStatus?.accountTypeAvailable === true &&
    onboardingStatus?.accountApplicationSubmitted !== true;

  const pinAlreadyConfigured =
    onboardingStatus?.pinConfigured === true;

  return (
    <div
      className={`app-shell ${
        darkMode ? "user-theme-dark" : "user-theme-light"
      }`}
    >
      <aside className={`sidebar ${open ? "sidebar-open" : ""}`}>
        <div className="brand">
          <span className="brand-mark">
            <Wallet size={21} />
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

        <div className="nav-caption">WORKSPACE</div>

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
              <strong>Secure banking</strong>
              <small>Your activity is protected</small>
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
            <span className="eyebrow">PERSONAL BANKING</span>
            <strong>
              Welcome back, {user?.username || "Customer"}
            </strong>
          </div>

          <div className="topbar-actions">
            <button
              className="theme-toggle"
              onClick={toggleTheme}
              title={darkMode ? "Switch to light mode" : "Switch to dark mode"}
              aria-label={darkMode ? "Switch to light mode" : "Switch to dark mode"}
            >
              {darkMode ? <Sun size={19} /> : <Moon size={19} />}
              <span>{darkMode ? "Light Mode" : "Dark Mode"}</span>
            </button>

            <div className="profile">
              <div className="avatar">
                {(user?.username || "U").slice(0, 1).toUpperCase()}
              </div>

              <div>
                <strong>{user?.username}</strong>
                <small>{user?.role || "USER"}</small>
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

            {needsPinSetup && (
              <div
                role="dialog"
                aria-modal="true"
                aria-labelledby="transaction-pin-title"
                style={{
                  position: "fixed",
                  inset: 0,
                  zIndex: 10000,
                  background: "rgba(0, 0, 0, 0.78)",
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                  padding: "20px",
                }}
              >
                <div
                  style={{
                    width: "100%",
                    maxWidth: "430px",
                    background: darkMode ? "#172033" : "#ffffff",
                    color: darkMode ? "#ffffff" : "#172033",
                    borderRadius: "18px",
                    padding: "32px",
                    boxShadow: "0 20px 60px rgba(0,0,0,0.3)",
                  }}
                >
                  <div style={{ textAlign: "center", marginBottom: "24px" }}>
                    <div style={{ fontSize: "36px", marginBottom: "12px" }}>
                      🔐
                    </div>

                    <h2 id="transaction-pin-title">
                      {pinAlreadyConfigured
                        ? "Complete Your Account Application"
                        : "Secure Your Banking Account"}
                    </h2>

                    <p>
                      {pinAlreadyConfigured
                        ? "Enter your existing transaction PIN to complete your account application."
                        : "Your KYC has been approved! Create your 4-digit transaction PIN to continue."}
                    </p>
                  </div>

                  <form onSubmit={handlePinSubmit}>
                    <label style={{ display: "block", marginBottom: "8px" }}>
                      {pinAlreadyConfigured
                        ? "Your Transaction PIN"
                        : "Create Transaction PIN"}
                    </label>

                    <input
                      type="password"
                      inputMode="numeric"
                      autoComplete="new-password"
                      maxLength={4}
                      required
                      value={pinValue}
                      onChange={(event) =>
                        setPinValue(
                          event.target.value.replace(/\D/g, "").slice(0, 4)
                        )
                      }
                      placeholder="Enter 4-digit PIN"
                      style={{
                        width: "100%",
                        padding: "13px",
                        marginBottom: "18px",
                        borderRadius: "8px",
                        border: "1px solid #cbd5e1",
                        fontSize: "18px",
                        boxSizing: "border-box",
                      }}
                    />

                    {!pinAlreadyConfigured && (
                      <>
                        <label style={{ display: "block", marginBottom: "8px" }}>
                          Confirm Transaction PIN
                        </label>

                        <input
                          type="password"
                          inputMode="numeric"
                          autoComplete="new-password"
                          maxLength={4}
                          required
                          value={confirmPinValue}
                          onChange={(event) =>
                            setConfirmPinValue(
                              event.target.value.replace(/\D/g, "").slice(0, 4)
                            )
                          }
                          placeholder="Confirm 4-digit PIN"
                          style={{
                            width: "100%",
                            padding: "13px",
                            marginBottom: "18px",
                            borderRadius: "8px",
                            border: "1px solid #cbd5e1",
                            fontSize: "18px",
                            boxSizing: "border-box",
                          }}
                        />
                      </>
                    )}

                    {pinError && (
                      <p style={{ color: "#ef4444", marginBottom: "15px" }}>
                        {pinError}
                      </p>
                    )}

                    <button
                      type="submit"
                      disabled={pinSubmitting}
                      style={{
                        width: "100%",
                        padding: "14px",
                        border: "none",
                        borderRadius: "9px",
                        background: "#2563eb",
                        color: "#ffffff",
                        fontWeight: "600",
                        fontSize: "15px",
                        cursor: pinSubmitting ? "not-allowed" : "pointer",
                        opacity: pinSubmitting ? 0.7 : 1,
                      }}
                    >
                      {pinSubmitting
                        ? "Processing..."
                        : pinAlreadyConfigured
                          ? "Submit Account Application"
                          : "Create PIN & Continue"}
                    </button>
                  </form>

                  <p
                    style={{
                      textAlign: "center",
                      marginTop: "18px",
                      fontSize: "12px",
                      opacity: 0.7,
                    }}
                  >
                    Your transaction PIN is encrypted and securely stored.
                  </p>
                </div>
              </div>
            )}
          </div>
  );
}
