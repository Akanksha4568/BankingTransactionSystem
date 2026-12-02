
import React, { useEffect } from "react";
import { Navigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export default function ProtectedRoute({
  children,
  allowedRoles,
  allowTemporaryPassword = false,
}) {
  const { token, user } = useAuth();

  useEffect(() => {
    const handlePageShow = (event) => {
      if (event.persisted) {
        window.location.reload();
      }
    };

    window.addEventListener("pageshow", handlePageShow);

    return () => {
      window.removeEventListener("pageshow", handlePageShow);
    };
  }, []);

  if (!token || !user) {
    return <Navigate to="/login" replace />;
  }

  // Temporary-password users must change their password first.
  if (user.mustChangePassword && !allowTemporaryPassword) {
    return <Navigate to="/change-temporary-password" replace />;
  }

  // Normal users should not access the temporary password page.
  if (allowTemporaryPassword && !user.mustChangePassword) {
    return (
      <Navigate
        to={user.role === "ADMIN" ? "/admin" : "/"}
        replace
      />
    );
  }

  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return (
      <Navigate
        to={user.role === "ADMIN" ? "/admin" : "/"}
        replace
      />
    );
  }

  return children;
}
