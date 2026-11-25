
import { useCallback, useEffect, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import {
    ShieldAlert,
    ShieldCheck,
    RefreshCw,
    Clock,
    ArrowLeftRight
} from "lucide-react";

import BankFlowLayout from "../components/BankFlowLayout";
import { useAuth } from "../context/AuthContext";
import fraudService from "../services/fraudService";

import "./FraudAlerts.css";
const FraudAlerts = () => {
    const navigate = useNavigate();
    const location = useLocation();
    const { logout } = useAuth();

    const [alerts, setAlerts] = useState([]);
    const [expandedAlertId, setExpandedAlertId] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    const navItems = [
        { label: "Dashboard", path: "/customer-dashboard" },
        { label: "Accounts", path: "/customer-dashboard#accounts" },
        { label: "Transactions", path: "/transactions" },
        { label: "Fund Transfer", path: "/customer-dashboard#quick-actions" },
        { label: "Requests & Issues", path: "/customer-dashboard#customer-support" },
        { label: "AI Assistant", path: "/customer-dashboard#customer-support" },
        { label: "Settings", path: "/customer-dashboard#settings" }
    ];

    const handleLogout = () => {
        logout();
        navigate("/login", { replace: true });
    };

    const fetchAlerts = useCallback(async () => {
        try {
            setLoading(true);
            setError("");

            const response = await fraudService.getFraudAlerts({
                page: 0,
                size: 10
            });

            setAlerts(response?.content || []);
        } catch (err) {
            console.error("Failed to load fraud alerts:", err);
            setError(
                "Unable to load fraud alerts. Please try again."
            );
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        fetchAlerts();
    }, [fetchAlerts]);

    // Open the alert referenced by a clicked fraud/security notification.
    useEffect(() => {
        const transactionId = location.state?.openFraudTransactionId;
        if (!transactionId || alerts.length === 0) return;

        const matchingAlert = alerts.find(
            (alert) => String(alert.transactionId) === String(transactionId)
        );

        if (matchingAlert) {
            setExpandedAlertId(String(matchingAlert.transactionId));
        }

        // Consume the one-time navigation state so refresh does not reopen it.
        navigate(location.pathname, { replace: true, state: null });
    }, [alerts, location.pathname, location.state, navigate]);

    const formatDate = (date) => {
        if (!date) return "Date unavailable";

        return new Date(date).toLocaleString("en-IN", {
            day: "2-digit",
            month: "short",
            year: "numeric",
            hour: "2-digit",
            minute: "2-digit"
        });
    };

    return (
        <BankFlowLayout
            navItems={navItems}
            activePage="Fraud Alerts"
            onLogout={handleLogout}
        >
            <div className="fraud-alerts-page">

                <section className="fraud-alerts-header">
                    <div>
                        <h1>Fraud Alerts</h1>
                        <p>
                            Review security alerts associated with
                            your banking transactions.
                        </p>
                    </div>

                    <button
                        type="button"
                        className="fraud-refresh-button"
                        onClick={fetchAlerts}
                        disabled={loading}
                    >
                        <RefreshCw size={17} />
                        {loading ? "Refreshing..." : "Refresh"}
                    </button>
                </section>

                <section className="fraud-alerts-panel">
                    <div className="fraud-panel-heading">
                        <div className="fraud-heading-icon">
                            <ShieldAlert size={23} />
                        </div>
                        <div>
                            <h2>Security Activity</h2>
                            <p>Your recent fraud evaluations</p>
                        </div>
                    </div>

                    {loading ? (
                        <div className="fraud-empty-state">
                            Loading fraud alerts...
                        </div>
                    ) : error ? (
                        <div className="fraud-error-state">
                            <p>{error}</p>
                            <button
                                type="button"
                                onClick={fetchAlerts}
                            >
                                Try Again
                            </button>
                        </div>
                    ) : alerts.length === 0 ? (
                        <div className="fraud-empty-state">
                            <ShieldCheck size={42} />
                            <h3>No Fraud Alerts</h3>
                            <p>
                                No fraud alerts are currently
                                available for your account.
                            </p>
                        </div>
                    ) : (
                        <div className="fraud-alert-list">
                            {alerts.map((alert) => {
                                const decision = String(
                                    alert.decision || ""
                                ).toUpperCase();

                                const isBlocked = decision === "BLOCK";

                                const isExpanded = expandedAlertId === String(alert.transactionId);

                                return (
                                    <article
                                        className={`fraud-alert-card ${isExpanded ? "fraud-alert-card-expanded" : ""}`}
                                        key={alert.transactionId}
                                    >
                                        <div className={`fraud-alert-icon ${
                                            isBlocked
                                                ? "fraud-blocked"
                                                : "fraud-review"
                                        }`}>
                                            {isBlocked
                                                ? <ShieldAlert size={22} />
                                                : <ShieldCheck size={22} />}
                                        </div>

                                        <div className="fraud-alert-details">
                                            <div className="fraud-alert-title">
                                                <h3>
                                                    {isBlocked
                                                        ? "Transaction Blocked"
                                                        : decision === "REVIEW"
                                                            ? "Transaction Under Review"
                                                            : "Security Evaluation"}
                                                </h3>

                                                <span className={`fraud-decision ${
                                                    isBlocked
                                                        ? "decision-blocked"
                                                        : "decision-review"
                                                }`}>
                                                    {decision || "UNKNOWN"}
                                                </span>
                                            </div>

                                            <p className="fraud-transaction-id">
                                                Transaction ID:{" "}
                                                {alert.transactionId || "Unavailable"}
                                            </p>

                                            <span className="fraud-alert-date">
                                                <Clock size={14} />
                                                {formatDate(alert.evaluatedAt)}
                                            </span>
                                        </div>

                                        <button
                                            type="button"
                                            className="fraud-alert-view-button"
                                            onClick={() => setExpandedAlertId(isExpanded ? null : String(alert.transactionId))}
                                            aria-expanded={isExpanded}
                                        >
                                            {isExpanded ? "Hide details" : "View details"}
                                        </button>

                                        {isExpanded && (
                                            <div className="fraud-alert-expanded-details">
                                                <h4>Fraud evaluation details</h4>
                                                <div className="fraud-detail-score">
                                                    <span>Risk score</span>
                                                    <strong>{Number(alert.riskScore ?? 0)} / 100</strong>
                                                </div>
                                                <div className="fraud-detail-row">
                                                    <span>Decision</span>
                                                    <strong>{decision || "UNKNOWN"}</strong>
                                                </div>
                                                <div className="fraud-detail-row">
                                                    <span>Evaluated at</span>
                                                    <strong>{formatDate(alert.evaluatedAt)}</strong>
                                                </div>
                                                <div className="fraud-triggered-rules">
                                                    <strong>Triggered rules</strong>
                                                    {Array.isArray(alert.triggeredRules) && alert.triggeredRules.length > 0 ? (
                                                        <ul>
                                                            {alert.triggeredRules.map((rule, index) => (
                                                                <li key={`${alert.transactionId}-${index}`}>{rule}</li>
                                                            ))}
                                                        </ul>
                                                    ) : (
                                                        <p>No triggered rules were provided for this evaluation.</p>
                                                    )}
                                                </div>
                                            </div>
                                        )}
                                    </article>
                                );
                            })}
                        </div>
                    )}
                </section>

                <footer className="fraud-alerts-footer">
                    © 2026 BankFlow Digital Banking Platform
                </footer>

            </div>
        </BankFlowLayout>
    );
};

export default FraudAlerts;
