
import { useNavigate } from "react-router-dom";
import {
    UserRound,
    ShieldCheck,
    LockKeyhole,
    Mail,
    BadgeCheck,
    LogOut,
    Settings as SettingsIcon,
    Info
} from "lucide-react";

import { useAuth } from "../context/AuthContext";
import BankFlowLayout from "../components/BankFlowLayout";

import "./AdminSettings.css";

const ADMIN_NAV_ITEMS = [
    { label: "Dashboard", path: "/admin" },
    { label: "Customers", path: "/admin/customers" },
    { label: "Accounts", path: "/admin/accounts" },
    { label: "Transactions", path: "/admin/transactions" },
    { label: "Fraud & Security", path: "/admin/fraud" },
    { label: "Audit Logs", path: "/admin/audit-logs" },
    { label: "Settings", path: "/admin/settings" }
];

const AdminSettings = () => {
    const navigate = useNavigate();
    const { email, role, logout, isAuthenticated } = useAuth();

    const normalizedRole = String(role || "")
        .replace(/^ROLE_/, "")
        .toUpperCase();

    const handleLogout = () => {
        logout();
        navigate("/login", { replace: true });
    };

    return (
        <BankFlowLayout
            navItems={ADMIN_NAV_ITEMS}
            activePage="Settings"
            onLogout={handleLogout}
        >
            <div className="admin-settings-page">
                <section className="admin-settings-header">
                    <div>
                        <h1>Administration Settings</h1>
                        <p>
                            Manage your administrator account information
                            and review account security details.
                        </p>
                    </div>

                    <div className="admin-settings-header-icon">
                        <SettingsIcon size={23} />
                    </div>
                </section>

                <section className="admin-settings-profile-card">
                    <div className="admin-settings-avatar">
                        <UserRound size={30} />
                    </div>

                    <div className="admin-settings-profile-info">
                        <h2>Administrator Account</h2>
                        <p>{email || "Email unavailable"}</p>
                        <span>
                            <BadgeCheck size={14} />
                            {normalizedRole || "UNKNOWN"}
                        </span>
                    </div>

                    <div className="admin-settings-session-status">
                        <span className="admin-settings-status-dot" />
                        {isAuthenticated ? "Authenticated" : "Not authenticated"}
                    </div>
                </section>

                <div className="admin-settings-grid">
                    <section className="admin-settings-card">
                        <div className="admin-settings-card-heading">
                            <div className="admin-settings-card-icon profile">
                                <UserRound size={20} />
                            </div>
                            <div>
                                <h3>Profile Information</h3>
                                <p>Current administrator account details</p>
                            </div>
                        </div>

                        <div className="admin-settings-field">
                            <label>Email Address</label>
                            <div>
                                <Mail size={16} />
                                <span>{email || "Not available"}</span>
                            </div>
                        </div>

                        <div className="admin-settings-field">
                            <label>Account Role</label>
                            <div>
                                <BadgeCheck size={16} />
                                <span>{normalizedRole || "Not available"}</span>
                            </div>
                        </div>

                        <p className="admin-settings-note">
                            Profile information is currently read-only.
                        </p>
                    </section>

                    <section className="admin-settings-card">
                        <div className="admin-settings-card-heading">
                            <div className="admin-settings-card-icon security">
                                <ShieldCheck size={20} />
                            </div>
                            <div>
                                <h3>Account Security</h3>
                                <p>Authentication and access information</p>
                            </div>
                        </div>

                        <div className="admin-settings-security-item">
                            <div className="admin-settings-security-icon">
                                <LockKeyhole size={18} />
                            </div>
                            <div>
                                <strong>JWT Authentication</strong>
                                <p>
                                    BankFlow uses token-based authentication
                                    for protected access.
                                </p>
                            </div>
                        </div>

                        <div className="admin-settings-security-item">
                            <div className="admin-settings-security-icon">
                                <ShieldCheck size={18} />
                            </div>
                            <div>
                                <strong>Role-based Authorization</strong>
                                <p>
                                    Administrator routes are restricted
                                    to authorized ADMIN accounts.
                                </p>
                            </div>
                        </div>
                    </section>
                </div>

                <section className="admin-settings-card admin-settings-session-card">
                    <div className="admin-settings-card-heading">
                        <div className="admin-settings-card-icon session">
                            <Info size={20} />
                        </div>
                        <div>
                            <h3>Session Management</h3>
                            <p>Manage your current BankFlow session</p>
                        </div>
                    </div>

                    <div className="admin-settings-session-row">
                        <div>
                            <strong>Current Session</strong>
                            <p>
                                Sign out when you have finished
                                your administrative work.
                            </p>
                        </div>

                        <button
                            type="button"
                            className="admin-settings-logout"
                            onClick={handleLogout}
                        >
                            <LogOut size={16} />
                            Sign Out
                        </button>
                    </div>
                </section>

                <footer className="admin-settings-footer">
                    © 2026 BankFlow Digital Banking Platform
                </footer>
            </div>
        </BankFlowLayout>
    );
};

export default AdminSettings;
