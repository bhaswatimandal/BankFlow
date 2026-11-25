
import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
    ShieldAlert,
    ShieldCheck,
    RefreshCw,
    Search,
    Clock,
    ChevronLeft,
    ChevronRight,
    AlertTriangle,
    Activity
} from "lucide-react";

import BankFlowLayout from "../components/BankFlowLayout";
import { useAuth } from "../context/AuthContext";
import fraudService from "../services/fraudService";

import "./AdminFraudMonitoring.css";

const PAGE_SIZE = 10;

const ADMIN_NAV_ITEMS = [
    { label: "Dashboard", path: "/admin" },
    { label: "Customers", path: "/admin/customers" },
    { label: "Accounts", path: "/admin/accounts" },
    { label: "Transactions", path: "/admin/transactions" },
    { label: "Fraud & Security", path: "/admin/fraud" },
    { label: "Audit Logs", path: "/admin/audit-logs" },
    { label: "Settings", path: "/admin/settings" }
];

const AdminFraudMonitoring = () => {
    const navigate = useNavigate();
    const { logout } = useAuth();

    const [alerts, setAlerts] = useState([]);
    const [page, setPage] = useState(0);
    const [totalPages, setTotalPages] = useState(0);
    const [totalElements, setTotalElements] = useState(0);
    const [decisionFilter, setDecisionFilter] = useState("ALL");
    const [searchTerm, setSearchTerm] = useState("");
    const [expandedAlertId, setExpandedAlertId] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    const handleLogout = () => {
        logout();
        navigate("/login", { replace: true });
    };

    const fetchAlerts = useCallback(async () => {
        try {
            setLoading(true);
            setError("");

            const response = await fraudService.getFraudAlerts({
                page,
                size: PAGE_SIZE,
                decision: decisionFilter === "ALL"
                    ? undefined
                    : decisionFilter
            });

            setAlerts(response?.content || []);
            setTotalPages(response?.totalPages || 0);
            setTotalElements(response?.totalElements || 0);
            setExpandedAlertId(null);
        } catch (err) {
            console.error("Failed to fetch admin fraud alerts:", err);
            setError("Unable to load fraud monitoring data. Please try again.");
        } finally {
            setLoading(false);
        }
    }, [page, decisionFilter]);

    useEffect(() => {
        fetchAlerts();
    }, [fetchAlerts]);

    const filteredAlerts = alerts.filter((alert) => {
        const search = searchTerm.trim().toLowerCase();

        return (
            !search ||
            String(alert.transactionId || "").toLowerCase().includes(search) ||
            String(alert.decision || "").toLowerCase().includes(search) ||
            (alert.triggeredRules || []).some((rule) =>
                String(rule).toLowerCase().includes(search)
            )
        );
    });

    const reviewCount = alerts.filter(
        (alert) => alert.decision?.toUpperCase() === "REVIEW"
    ).length;

    const blockedCount = alerts.filter(
        (alert) => alert.decision?.toUpperCase() === "BLOCK"
    ).length;

    const formatDate = (value) => {
        if (!value) return "Date unavailable";

        const date = new Date(value);

        if (Number.isNaN(date.getTime())) {
            return "Date unavailable";
        }

        return date.toLocaleString("en-IN", {
            day: "2-digit",
            month: "short",
            year: "numeric",
            hour: "2-digit",
            minute: "2-digit"
        });
    };

    const getRiskLevel = (score) => {
        const value = Number(score);

        if (value >= 70) return "high";
        if (value >= 40) return "medium";
        return "low";
    };

    const handleFilterChange = (value) => {
        setDecisionFilter(value);
        setPage(0);
    };

    return (
        <BankFlowLayout
            navItems={ADMIN_NAV_ITEMS}
            activePage="Fraud & Security"
            onLogout={handleLogout}
        >
            <div className="admin-fraud-page">
                <section className="admin-fraud-header">
                    <div>
                        <h1>Fraud Monitoring</h1>
                        <p>
                            Monitor system-wide fraud evaluations and
                            review suspicious transaction activity.
                        </p>
                    </div>

                    <button
                        type="button"
                        className="admin-fraud-refresh"
                        onClick={fetchAlerts}
                        disabled={loading}
                    >
                        <RefreshCw
                            size={17}
                            className={loading ? "admin-fraud-spin" : ""}
                        />
                        Refresh
                    </button>
                </section>

                <section className="admin-fraud-summary">
                    <article className="admin-fraud-summary-card">
                        <div className="admin-fraud-summary-icon total">
                            <Activity size={22} />
                        </div>
                        <div>
                            <span>Total Fraud Alerts</span>
                            <strong>{totalElements}</strong>
                        </div>
                    </article>

                    <article className="admin-fraud-summary-card">
                        <div className="admin-fraud-summary-icon review">
                            <AlertTriangle size={22} />
                        </div>
                        <div>
                            <span>Review on Current Page</span>
                            <strong>{reviewCount}</strong>
                        </div>
                    </article>

                    <article className="admin-fraud-summary-card">
                        <div className="admin-fraud-summary-icon blocked">
                            <ShieldAlert size={22} />
                        </div>
                        <div>
                            <span>Blocked on Current Page</span>
                            <strong>{blockedCount}</strong>
                        </div>
                    </article>
                </section>

                <section className="admin-fraud-panel">
                    <div className="admin-fraud-panel-heading">
                        <div>
                            <h2>Fraud Evaluation Records</h2>
                            <p>
                                System-wide REVIEW and BLOCK decisions
                            </p>
                        </div>

                        <span className="admin-fraud-record-count">
                            {totalElements} records
                        </span>
                    </div>

                    <div className="admin-fraud-toolbar">
                        <div className="admin-fraud-search">
                            <Search size={17} />
                            <input
                                type="text"
                                placeholder="Search transaction ID or triggered rule..."
                                value={searchTerm}
                                onChange={(event) =>
                                    setSearchTerm(event.target.value)
                                }
                            />
                        </div>

                        <select
                            value={decisionFilter}
                            onChange={(event) =>
                                handleFilterChange(event.target.value)
                            }
                            aria-label="Filter fraud decisions"
                        >
                            <option value="ALL">All Decisions</option>
                            <option value="REVIEW">Review</option>
                            <option value="BLOCK">Blocked</option>
                        </select>
                    </div>

                    {error && (
                        <div className="admin-fraud-error">
                            <span>{error}</span>
                            <button type="button" onClick={fetchAlerts}>
                                Retry
                            </button>
                        </div>
                    )}

                    {loading ? (
                        <div className="admin-fraud-state">
                            <RefreshCw className="admin-fraud-spin" />
                            <p>Loading fraud evaluations...</p>
                        </div>
                    ) : !error && filteredAlerts.length === 0 ? (
                        <div className="admin-fraud-state">
                            <ShieldCheck size={38} />
                            <h3>
                                {alerts.length === 0
                                    ? "No fraud alerts found"
                                    : "No matching records"}
                            </h3>
                            <p>
                                {alerts.length === 0
                                    ? "No REVIEW or BLOCK evaluations are available for this filter."
                                    : "Try a different transaction ID or search term."}
                            </p>
                        </div>
                    ) : !error ? (
                        <>
                            <div className="admin-fraud-table-wrapper">
                                <table className="admin-fraud-table">
                                    <thead>
                                        <tr>
                                            <th>Transaction ID</th>
                                            <th>Risk Score</th>
                                            <th>Decision</th>
                                            <th>Evaluated At</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>

                                    <tbody>
                                        {filteredAlerts.map((alert) => {
                                            const decision = String(
                                                alert.decision || "UNKNOWN"
                                            ).toUpperCase();

                                            const isBlocked = decision === "BLOCK";
                                            const alertId = String(alert.transactionId);
                                            const isExpanded = expandedAlertId === alertId;
                                            const riskLevel = getRiskLevel(alert.riskScore);

                                            return (
                                                <tr key={alertId}>
                                                    <td>
                                                        <div className="admin-fraud-transaction">
                                                            <span className={`admin-fraud-row-icon ${isBlocked ? "blocked" : "review"}`}>
                                                                {isBlocked
                                                                    ? <ShieldAlert size={17} />
                                                                    : <ShieldCheck size={17} />}
                                                            </span>
                                                            <span>{alert.transactionId || "Unavailable"}</span>
                                                        </div>
                                                    </td>

                                                    <td>
                                                        <span className={`admin-fraud-risk ${riskLevel}`}>
                                                            {Number(alert.riskScore ?? 0)} / 100
                                                        </span>
                                                    </td>

                                                    <td>
                                                        <span className={`admin-fraud-decision ${isBlocked ? "blocked" : "review"}`}>
                                                            {decision}
                                                        </span>
                                                    </td>

                                                    <td>
                                                        <span className="admin-fraud-date">
                                                            <Clock size={14} />
                                                            {formatDate(alert.evaluatedAt)}
                                                        </span>
                                                    </td>

                                                    <td>
                                                        <button
                                                            type="button"
                                                            className="admin-fraud-details-button"
                                                            onClick={() =>
                                                                setExpandedAlertId(
                                                                    isExpanded ? null : alertId
                                                                )
                                                            }
                                                            aria-expanded={isExpanded}
                                                        >
                                                            {isExpanded ? "Hide Details" : "View Details"}
                                                        </button>

                                                        {isExpanded && (
                                                            <div className="admin-fraud-expanded">
                                                                <h4>Evaluation Details</h4>

                                                                <div>
                                                                    <span>Decision</span>
                                                                    <strong>{decision}</strong>
                                                                </div>

                                                                <div>
                                                                    <span>Risk Score</span>
                                                                    <strong>{Number(alert.riskScore ?? 0)} / 100</strong>
                                                                </div>

                                                                <div>
                                                                    <span>Evaluated At</span>
                                                                    <strong>{formatDate(alert.evaluatedAt)}</strong>
                                                                </div>

                                                                <div className="admin-fraud-rules">
                                                                    <strong>Triggered Rules</strong>
                                                                    {Array.isArray(alert.triggeredRules) &&
                                                                    alert.triggeredRules.length > 0 ? (
                                                                        <ul>
                                                                            {alert.triggeredRules.map((rule, index) => (
                                                                                <li key={`${alertId}-${index}`}>
                                                                                    {rule}
                                                                                </li>
                                                                            ))}
                                                                        </ul>
                                                                    ) : (
                                                                        <p>No triggered rules recorded.</p>
                                                                    )}
                                                                </div>
                                                            </div>
                                                        )}
                                                    </td>
                                                </tr>
                                            );
                                        })}
                                    </tbody>
                                </table>
                            </div>

                            <div className="admin-fraud-pagination">
                                <span>
                                    Page {totalPages === 0 ? 0 : page + 1} of {totalPages}
                                </span>

                                <div>
                                    <button
                                        type="button"
                                        onClick={() => setPage((current) => Math.max(0, current - 1))}
                                        disabled={page === 0 || loading}
                                        aria-label="Previous page"
                                    >
                                        <ChevronLeft size={17} />
                                        Previous
                                    </button>

                                    <button
                                        type="button"
                                        onClick={() => setPage((current) => Math.min(totalPages - 1, current + 1))}
                                        disabled={page >= totalPages - 1 || loading || totalPages === 0}
                                        aria-label="Next page"
                                    >
                                        Next
                                        <ChevronRight size={17} />
                                    </button>
                                </div>
                            </div>
                        </>
                    ) : null}
                </section>
            </div>
        </BankFlowLayout>
    );
};

export default AdminFraudMonitoring;
