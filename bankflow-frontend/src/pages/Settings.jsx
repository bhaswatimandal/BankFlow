
import { useCallback, useEffect, useState } from "react";
import {
    UserRound,
    ShieldCheck,
    Bell,
    MonitorSmartphone,
    RefreshCw,
    LockKeyhole,
    Mail,
    Fingerprint
} from "lucide-react";

import BankFlowLayout from "../components/BankFlowLayout";
import { useAuth } from "../context/AuthContext";
import authService from "../services/authService";

import "./Settings.css";

const Settings = () => {
    const { customerId, email } = useAuth();

    const [customer, setCustomer] = useState(null);
    const [loading, setLoading] = useState(true);
    const [refreshing, setRefreshing] = useState(false);
    const [error, setError] = useState("");

    const loadCustomerDetails = useCallback(async (isRefresh = false) => {
        if (!customerId) {
            setError("Customer information is unavailable.");
            setLoading(false);
            return;
        }

        try {
            if (isRefresh) {
                setRefreshing(true);
            } else {
                setLoading(true);
            }

            setError("");

            const response = await authService.getCustomerById(customerId);
            setCustomer(response);
        } catch (err) {
            console.error("Failed to load customer profile:", err);
            setError("Unable to load your profile details.");
        } finally {
            setLoading(false);
            setRefreshing(false);
        }
    }, [customerId]);

    useEffect(() => {
        loadCustomerDetails();
    }, [loadCustomerDetails]);

    const displayName =
        customer?.customerName ||
        (email ? email.split("@")[0] : "BankFlow Customer");

    const initials = displayName
        .split(/[.\s_-]+/)
        .filter(Boolean)
        .slice(0, 2)
        .map((part) => part[0].toUpperCase())
        .join("");

    return (
        <BankFlowLayout activePage="Settings">
            <div className="settings-page">
                <div className="settings-header">
                    <div>
                        <span className="settings-eyebrow">ACCOUNT MANAGEMENT</span>
                        <h1>Settings</h1>
                        <p>Manage your personal information and account security.</p>
                    </div>

                    <button
                        type="button"
                        className="settings-refresh-btn"
                        onClick={() => loadCustomerDetails(true)}
                        disabled={loading || refreshing}
                    >
                        <RefreshCw
                            size={16}
                            className={refreshing ? "settings-spin" : ""}
                        />
                        Refresh
                    </button>
                </div>

                <div className="settings-profile-banner">
                    <div className="settings-avatar">
                        {initials || "BF"}
                    </div>

                    <div className="settings-profile-summary">
                        <h2>{displayName}</h2>
                        <p>{email || "Email unavailable"}</p>
                        <span className="settings-customer-id">
                            Customer ID: {customerId || "Unavailable"}
                        </span>
                    </div>

                    <div className="settings-verified">
                        <ShieldCheck size={16} />
                        Customer Account
                    </div>
                </div>

                <div className="settings-section-heading">
                    <div>
                        <h2>Account Preferences</h2>
                        <p>Review your account information and available settings.</p>
                    </div>
                </div>

                <div className="settings-grid">
                    <section className="settings-card settings-profile-card">
                        <div className="settings-card-heading">
                            <div className="settings-card-icon profile-icon">
                                <UserRound size={20} />
                            </div>
                            <div>
                                <h3>Personal Information</h3>
                                <p>Your registered customer details</p>
                            </div>
                        </div>

                        {loading ? (
                            <div className="settings-state">Loading profile...</div>
                        ) : error ? (
                            <div className="settings-error">
                                <p>{error}</p>
                                <button
                                    type="button"
                                    onClick={() => loadCustomerDetails()}
                                >
                                    Try again
                                </button>
                            </div>
                        ) : (
                            <div className="settings-details">
                                <div className="settings-detail-row">
                                    <span>Full Name</span>
                                    <strong>
                                        {customer?.customerName || "Not available"}
                                    </strong>
                                </div>

                                <div className="settings-detail-row">
                                    <span>Email Address</span>
                                    <strong>{email || "Not available"}</strong>
                                </div>

                                <div className="settings-detail-row">
                                    <span>Customer ID</span>
                                    <strong>{customerId || "Not available"}</strong>
                                </div>

                                <div className="settings-readonly-note">
                                    <LockKeyhole size={15} />
                                    Profile details are currently read-only.
                                </div>
                            </div>
                        )}
                    </section>

                    <section className="settings-card">
                        <div className="settings-card-heading">
                            <div className="settings-card-icon security-icon">
                                <ShieldCheck size={20} />
                            </div>
                            <div>
                                <h3>Security</h3>
                                <p>Protect your banking account</p>
                            </div>
                        </div>

                        <div className="settings-feature-row">
                            <LockKeyhole size={18} />
                            <div>
                                <strong>Password Management</strong>
                                <span>Password change is not yet available.</span>
                            </div>
                        </div>

                        <div className="settings-feature-row">
                            <Fingerprint size={18} />
                            <div>
                                <strong>Authentication</strong>
                                <span>Your account uses authenticated access.</span>
                            </div>
                        </div>
                    </section>

                    <section className="settings-card settings-placeholder-card">
                        <div className="settings-card-heading">
                            <div className="settings-card-icon notification-icon">
                                <Bell size={20} />
                            </div>
                            <div>
                                <h3>Notification Preferences</h3>
                                <p>Manage how you receive account updates</p>
                            </div>
                        </div>
                        <p className="settings-coming-soon">
                            Preference controls will be added after the notification
                            preferences API is available.
                        </p>
                    </section>

                    <section className="settings-card settings-placeholder-card">
                        <div className="settings-card-heading">
                            <div className="settings-card-icon devices-icon">
                                <MonitorSmartphone size={20} />
                            </div>
                            <div>
                                <h3>Sessions & Devices</h3>
                                <p>Review your active sessions and devices</p>
                            </div>
                        </div>
                        <p className="settings-coming-soon">
                            Session management will be added when the backend
                            supports session tracking.
                        </p>
                    </section>
                </div>
            </div>
        </BankFlowLayout>
    );
};

export default Settings;
