
import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
    ClipboardList,
    RefreshCw,
    Search,
    Eye,
    ChevronLeft,
    ChevronRight,
    X,
    ShieldCheck,
    Clock3
} from "lucide-react";

import BankFlowLayout from "../components/BankFlowLayout";
import { useAuth } from "../context/AuthContext";
import auditLogService from "../services/auditLogService";

import "./AdminAuditLogs.css";

const NAV_ITEMS = [
    { label: "Dashboard", path: "/admin" },
    { label: "Customers", path: "/admin/customers" },
    { label: "Accounts", path: "/admin/accounts" },
    { label: "Transactions", path: "/admin/transactions" },
    { label: "Fraud Monitoring", path: "/admin/fraud" },
    { label: "Audit Logs", path: "/admin/audit-logs" },
    { label: "Settings", path: "/admin/settings" }
];

const INITIAL_FILTERS = {
    serviceName: "",
    eventType: "",
    actorType: "",
    outcome: ""
};

const AdminAuditLogs = () => {
    const navigate = useNavigate();
    const { logout } = useAuth();

    const [auditLogs, setAuditLogs] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    const [filters, setFilters] = useState(INITIAL_FILTERS);
    const [appliedFilters, setAppliedFilters] = useState(INITIAL_FILTERS);

    const [page, setPage] = useState(0);
    const [pageSize, setPageSize] = useState(20);
    const [totalPages, setTotalPages] = useState(0);
    const [totalElements, setTotalElements] = useState(0);

    const [selectedLog, setSelectedLog] = useState(null);

    const handleLogout = () => {
        logout();
        navigate("/login", { replace: true });
    };

    const fetchAuditLogs = useCallback(async () => {
        try {
            setLoading(true);
            setError("");

            const response = await auditLogService.getAuditLogs({
                page,
                size: pageSize,
                ...appliedFilters
            });

            setAuditLogs(response?.content || []);
            setTotalPages(response?.totalPages || 0);
            setTotalElements(response?.totalElements || 0);

        } catch (err) {
            console.error("Failed to load audit logs:", err);
            setError(
                "Unable to load audit logs. Please check your connection and try again."
            );
            setAuditLogs([]);
        } finally {
            setLoading(false);
        }
    }, [page, pageSize, appliedFilters]);

    useEffect(() => {
        fetchAuditLogs();
    }, [fetchAuditLogs]);

    const handleFilterChange = (event) => {
        const { name, value } = event.target;

        setFilters((previous) => ({
            ...previous,
            [name]: value
        }));
    };

    const handleApplyFilters = (event) => {
        event.preventDefault();
        setPage(0);
        setAppliedFilters({ ...filters });
    };

    const handleClearFilters = () => {
        setFilters(INITIAL_FILTERS);
        setPage(0);
        setAppliedFilters(INITIAL_FILTERS);
    };

    const formatDate = (value) => {
        if (!value) return "Not available";

        const date = new Date(value);

        if (Number.isNaN(date.getTime())) {
            return "Not available";
        }

        return date.toLocaleString("en-IN", {
            day: "2-digit",
            month: "short",
            year: "numeric",
            hour: "2-digit",
            minute: "2-digit",
            second: "2-digit"
        });
    };

    const getOutcomeClass = (outcome) => {
        const normalized = String(outcome || "").toUpperCase();

        if (normalized === "SUCCESS") return "audit-status-success";
        if (normalized === "FAILURE" || normalized === "FAILED") {
            return "audit-status-failure";
        }
        if (normalized === "BLOCKED") return "audit-status-blocked";

        return "audit-status-default";
    };

    const currentStart = totalElements === 0
        ? 0
        : page * pageSize + 1;

    const currentEnd = Math.min(
        (page + 1) * pageSize,
        totalElements
    );

    return (
        <BankFlowLayout
            navItems={NAV_ITEMS}
            activePage="Audit Logs"
            onLogout={handleLogout}
        >
            <div className="admin-audit-page">

                <section className="audit-page-header">
                    <div>
                        <span className="audit-eyebrow">
                            BANKFLOW SECURITY & COMPLIANCE
                        </span>

                        <h1>
                            <ClipboardList size={29} />
                            Audit Logs
                        </h1>

                        <p>
                            Monitor and review recorded system activities
                            across BankFlow services.
                        </p>
                    </div>

                    <div className="audit-secure-indicator">
                        <ShieldCheck size={18} />
                        <span>Read-only audit access</span>
                    </div>
                </section>

                <section className="audit-summary-card">
                    <div className="audit-summary-icon">
                        <ClipboardList size={24} />
                    </div>

                    <div>
                        <span>Total Audit Records</span>
                        <h2>
                            {loading ? "Loading..." : totalElements.toLocaleString("en-IN")}
                        </h2>
                        <p>Recorded system events</p>
                    </div>
                </section>

                <section className="audit-filter-section">
                    <div className="audit-section-heading">
                        <div>
                            <h2>Activity Records</h2>
                            <p>Filter and inspect system audit events.</p>
                        </div>

                        <button
                            type="button"
                            className="audit-refresh-button"
                            onClick={fetchAuditLogs}
                            disabled={loading}
                        >
                            <RefreshCw
                                size={16}
                                className={loading ? "audit-spinning" : ""}
                            />
                            Refresh
                        </button>
                    </div>

                    <form
                        className="audit-filter-form"
                        onSubmit={handleApplyFilters}
                    >
                        <div className="audit-filter-field">
                            <label htmlFor="serviceName">Service Name</label>
                            <input
                                id="serviceName"
                                name="serviceName"
                                value={filters.serviceName}
                                onChange={handleFilterChange}
                                placeholder="e.g. TRANSACTION-SERVICE"
                            />
                        </div>

                        <div className="audit-filter-field">
                            <label htmlFor="eventType">Event Type</label>
                            <input
                                id="eventType"
                                name="eventType"
                                value={filters.eventType}
                                onChange={handleFilterChange}
                                placeholder="e.g. TRANSACTION_CREATED"
                            />
                        </div>

                        <div className="audit-filter-field">
                            <label htmlFor="actorType">Actor Type</label>
                            <input
                                id="actorType"
                                name="actorType"
                                value={filters.actorType}
                                onChange={handleFilterChange}
                                placeholder="e.g. CUSTOMER"
                            />
                        </div>

                        <div className="audit-filter-field">
                            <label htmlFor="outcome">Outcome</label>
                            <input
                                id="outcome"
                                name="outcome"
                                value={filters.outcome}
                                onChange={handleFilterChange}
                                placeholder="e.g. SUCCESS"
                            />
                        </div>

                        <div className="audit-filter-actions">
                            <button
                                type="submit"
                                className="audit-apply-button"
                                disabled={loading}
                            >
                                <Search size={16} />
                                Apply
                            </button>

                            <button
                                type="button"
                                className="audit-clear-button"
                                onClick={handleClearFilters}
                            >
                                Clear
                            </button>
                        </div>
                    </form>
                </section>

                <section className="audit-table-section">

                    {error && (
                        <div className="audit-error-message">
                            {error}
                            <button
                                type="button"
                                onClick={fetchAuditLogs}
                            >
                                Retry
                            </button>
                        </div>
                    )}

                    {!error && !loading && auditLogs.length === 0 && (
                        <div className="audit-empty-state">
                            <ClipboardList size={42} />
                            <h3>No audit records found</h3>
                            <p>
                                No records match the selected filters.
                            </p>
                        </div>
                    )}

                    {!error && auditLogs.length > 0 && (
                        <>
                            <div className="audit-table-wrapper">
                                <table className="audit-table">
                                    <thead>
                                        <tr>
                                            <th>Event</th>
                                            <th>Service</th>
                                            <th>Action</th>
                                            <th>Actor</th>
                                            <th>Outcome</th>
                                            <th>Timestamp</th>
                                            <th>Details</th>
                                        </tr>
                                    </thead>

                                    <tbody>
                                        {auditLogs.map((log) => (
                                            <tr key={log.auditId}>
                                                <td>
                                                    <span className="audit-event-name">
                                                        {log.eventType || "N/A"}
                                                    </span>
                                                    <small>
                                                        {log.eventId || "No event ID"}
                                                    </small>
                                                </td>

                                                <td>
                                                    {log.serviceName || "N/A"}
                                                </td>

                                                <td>
                                                    {log.action || "N/A"}
                                                </td>

                                                <td>
                                                    <span className="audit-actor">
                                                        {log.actorType || "N/A"}
                                                    </span>
                                                    <small>
                                                        {log.actorId || "System"}
                                                    </small>
                                                </td>

                                                <td>
                                                    <span className={`audit-status ${getOutcomeClass(log.outcome)}`}>
                                                        {log.outcome || "UNKNOWN"}
                                                    </span>
                                                </td>

                                                <td>
                                                    <span className="audit-date">
                                                        {formatDate(log.eventTimestamp)}
                                                    </span>
                                                </td>

                                                <td>
                                                    <button
                                                        type="button"
                                                        className="audit-view-button"
                                                        onClick={() => setSelectedLog(log)}
                                                        aria-label="View audit details"
                                                    >
                                                        <Eye size={16} />
                                                        View
                                                    </button>
                                                </td>
                                            </tr>
                                        ))}
                                    </tbody>
                                </table>
                            </div>

                            <div className="audit-pagination">
                                <div className="audit-pagination-info">
                                    Showing {currentStart}–{currentEnd} of{" "}
                                    {totalElements} records
                                </div>

                                <div className="audit-pagination-controls">
                                    <select
                                        value={pageSize}
                                        onChange={(event) => {
                                            setPageSize(Number(event.target.value));
                                            setPage(0);
                                        }}
                                        aria-label="Records per page"
                                    >
                                        <option value={10}>10 per page</option>
                                        <option value={20}>20 per page</option>
                                        <option value={50}>50 per page</option>
                                    </select>

                                    <button
                                        type="button"
                                        onClick={() => setPage((previous) => previous - 1)}
                                        disabled={page === 0 || loading}
                                        aria-label="Previous page"
                                    >
                                        <ChevronLeft size={18} />
                                    </button>

                                    <span>
                                        Page {totalPages === 0 ? 0 : page + 1} of {totalPages}
                                    </span>

                                    <button
                                        type="button"
                                        onClick={() => setPage((previous) => previous + 1)}
                                        disabled={page + 1 >= totalPages || loading}
                                        aria-label="Next page"
                                    >
                                        <ChevronRight size={18} />
                                    </button>
                                </div>
                            </div>
                        </>
                    )}

                    {loading && (
                        <div className="audit-loading-state">
                            <RefreshCw size={22} className="audit-spinning" />
                            <span>Loading audit records...</span>
                        </div>
                    )}
                </section>

                {selectedLog && (
                    <div
                        className="audit-modal-overlay"
                        onClick={() => setSelectedLog(null)}
                    >
                        <div
                            className="audit-details-modal"
                            role="dialog"
                            aria-modal="true"
                            aria-labelledby="audit-modal-title"
                            onClick={(event) => event.stopPropagation()}
                        >
                            <div className="audit-modal-header">
                                <div>
                                    <span>EVENT INSPECTION</span>
                                    <h2 id="audit-modal-title">
                                        Audit Record Details
                                    </h2>
                                </div>

                                <button
                                    type="button"
                                    onClick={() => setSelectedLog(null)}
                                    aria-label="Close details"
                                >
                                    <X size={20} />
                                </button>
                            </div>

                            <div className="audit-modal-content">
                                <div className="audit-detail-highlight">
                                    <Clock3 size={20} />
                                    <div>
                                        <span>Event Timestamp</span>
                                        <strong>
                                            {formatDate(selectedLog.eventTimestamp)}
                                        </strong>
                                    </div>
                                </div>

                                {[
                                    ["Audit ID", selectedLog.auditId],
                                    ["Event ID", selectedLog.eventId],
                                    ["Event Type", selectedLog.eventType],
                                    ["Service Name", selectedLog.serviceName],
                                    ["Action", selectedLog.action],
                                    ["Resource Type", selectedLog.resourceType],
                                    ["Resource ID", selectedLog.resourceId],
                                    ["Actor ID", selectedLog.actorId],
                                    ["Actor Type", selectedLog.actorType],
                                    ["Outcome", selectedLog.outcome],
                                    ["Correlation ID", selectedLog.correlationId]
                                ].map(([label, value]) => (
                                    <div className="audit-detail-row" key={label}>
                                        <span>{label}</span>
                                        <strong>{value || "Not available"}</strong>
                                    </div>
                                ))}
                            </div>

                            <div className="audit-modal-footer">
                                <span>
                                    <ShieldCheck size={15} />
                                    Read-only record
                                </span>

                                <button
                                    type="button"
                                    onClick={() => setSelectedLog(null)}
                                >
                                    Close
                                </button>
                            </div>
                        </div>
                    </div>
                )}

            </div>
        </BankFlowLayout>
    );
};

export default AdminAuditLogs;
