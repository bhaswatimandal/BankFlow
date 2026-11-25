
import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

const ProtectedRoute = ({ allowedRoles = [] }) => {
    const {
        isAuthenticated,
        role,
        isAuthReady
    } = useAuth();

    const location = useLocation();

    // Wait until refresh-token session restoration completes.
    if (!isAuthReady) {
        return (
            <div className="auth-loading">
                Restoring your BankFlow session...
            </div>
        );
    }

    // No valid session: redirect to login.
    if (!isAuthenticated) {
        return (
            <Navigate
                to="/login"
                state={{ from: location }}
                replace
            />
        );
    }

    // Normalize role before checking access.
    const normalizedRole = String(role || "")
        .replace(/^ROLE_/, "")
        .toUpperCase();

    const normalizedAllowedRoles = allowedRoles.map((allowedRole) =>
        String(allowedRole).replace(/^ROLE_/, "").toUpperCase()
    );

    // Prevent access to another role's dashboard.
    if (
        normalizedAllowedRoles.length > 0 &&
        !normalizedAllowedRoles.includes(normalizedRole)
    ) {
        const rolePaths = {
            ADMIN: "/admin",
            CUSTOMER: "/customer",
            OPERATOR: "/operator"
        };

        return (
            <Navigate
                to={rolePaths[normalizedRole] || "/login"}
                replace
            />
        );
    }

    return <Outlet />;
};

export default ProtectedRoute;
