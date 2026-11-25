
import { useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
    ClipboardList,
    RefreshCw,
    Search,
    AlertCircle,
    Clock3,
    CheckCircle2,
    UserCheck,
    X,
    MessageSquareText
} from "lucide-react";

import { useAuth } from "../context/AuthContext";
import BankFlowLayout from "../components/BankFlowLayout";
import customerIssueService from "../services/customerIssueService";

import "./CustomerSupportManagement.css";

const PAGE_SIZE = 50;

const ADMIN_NAV_ITEMS = [
    { label: "Dashboard", path: "/admin" },
    { label: "Customers", path: "/admin/customers" },
    { label: "Accounts", path: "/admin/accounts" },
    { label: "Transactions", path: "/admin/transactions" },
    { label: "Fraud & Security", path: "/admin/fraud" },
    { label: "Audit Logs", path: "/admin/audit-logs" },
    { label: "Settings", path: "/admin/settings" }
];

const OPERATOR_NAV_ITEMS = [
    { label: "Dashboard", path: "/operator" },
    { label: "Requests & Issues", path: "/operator/customer-support" }
];

const IN_PROGRESS_STATUSES = [
    "AI_ANALYZING",
    "AI_RESPONDED",
    "ESCALATED",
    "HUMAN_ASSIGNED"
];

const RESOLVED_STATUSES = [
    "RESOLVED",
    "HUMAN_RESOLVED",
    "CLOSED"
];

const formatText = (value) =>
    value ? String(value).replaceAll("_", " ") : "N/A";

const formatDate = (value) => {
    if (!value) return "N/A";

    const date = new Date(value);

    return Number.isNaN(date.getTime())
        ? "N/A"
        : date.toLocaleString("en-IN", {
            day: "2-digit",
            month: "short",
            year: "numeric",
            hour: "2-digit",
            minute: "2-digit"
        });
};

const getStatusClass = (status) => {
    if (RESOLVED_STATUSES.includes(status)) return "resolved";
    if (status === "OPEN") return "open";
    return "progress";
};

const CustomerSupportManagement = () => {
    const { logout, role } = useAuth();
    const navigate = useNavigate();
	const normalizedRole = String(role || "")
	    .replace(/^ROLE_/, "")
	    .toUpperCase();

	const navItems =
	    normalizedRole === "ADMIN"
	        ? ADMIN_NAV_ITEMS
	        : OPERATOR_NAV_ITEMS;
    const [issues, setIssues] = useState([]);
    const [selectedIssue, setSelectedIssue] = useState(null);
    const [activeFilter, setActiveFilter] = useState("ALL");
    const [searchTerm, setSearchTerm] = useState("");
    const [resolutionNotes, setResolutionNotes] = useState("");
    const [loading, setLoading] = useState(true);
    const [actionLoading, setActionLoading] = useState(false);
    const [error, setError] = useState("");
    const [actionError, setActionError] = useState("");

    const fetchIssues = useCallback(async () => {
        try {
            setLoading(true);
            setError("");

            const response =
                await customerIssueService.getAllIssues(0, PAGE_SIZE);

            const loadedIssues = response?.content || [];

            setIssues(loadedIssues);

            setSelectedIssue((current) =>
                current
                    ? loadedIssues.find(
                        (issue) => issue.issueId === current.issueId
                    ) || null
                    : null
            );
        } catch (err) {
            console.error("Failed to load customer support issues:", err);
            setError("Unable to load customer support requests.");
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        fetchIssues();
    }, [fetchIssues]);

    const counts = useMemo(() => ({
        ALL: issues.length,
        OPEN: issues.filter(
            (issue) => issue.status === "OPEN"
        ).length,
        IN_PROGRESS: issues.filter(
            (issue) => IN_PROGRESS_STATUSES.includes(issue.status)
        ).length,
        RESOLVED: issues.filter(
            (issue) => RESOLVED_STATUSES.includes(issue.status)
        ).length
    }), [issues]);

    const filteredIssues = useMemo(() => {
        const search = searchTerm.trim().toLowerCase();

        return issues.filter((issue) => {
            const status = String(issue.status || "").toUpperCase();

            const matchesFilter =
                activeFilter === "ALL" ||
                (activeFilter === "OPEN" && status === "OPEN") ||
                (activeFilter === "IN_PROGRESS" &&
                    IN_PROGRESS_STATUSES.includes(status)) ||
                (activeFilter === "RESOLVED" &&
                    RESOLVED_STATUSES.includes(status));

            const matchesSearch = !search || [
                issue.issueId,
                issue.customerId,
                issue.transactionId,
                issue.category,
                issue.description
            ].some((value) =>
                String(value || "").toLowerCase().includes(search)
            );

            return matchesFilter && matchesSearch;
        });
    }, [issues, activeFilter, searchTerm]);

    const handleLogout = () => {
        logout();
        navigate("/login", { replace: true });
    };

    const handleAssign = async () => {
        if (!selectedIssue) return;

        try {
            setActionLoading(true);
            setActionError("");

            const updated =
                await customerIssueService.assignIssue(
                    selectedIssue.issueId
                );

            setSelectedIssue(updated);
            await fetchIssues();
        } catch (err) {
            console.error("Issue assignment failed:", err);
            setActionError(
                err.response?.data?.message ||
                "Unable to assign this issue."
            );
        } finally {
            setActionLoading(false);
        }
    };

    const handleResolve = async (resolutionType) => {
        if (!selectedIssue) return;

        try {
            setActionLoading(true);
            setActionError("");

            const updated =
                await customerIssueService.resolveIssue(
                    selectedIssue.issueId,
                    resolutionType,
                    resolutionNotes.trim()
                );

            setSelectedIssue(updated);
            setResolutionNotes("");
            await fetchIssues();
        } catch (err) {
            console.error("Issue resolution failed:", err);
            setActionError(
                err.response?.data?.message ||
                "Unable to resolve this issue."
            );
        } finally {
            setActionLoading(false);
        }
    };

    const status = String(
        selectedIssue?.status || ""
    ).toUpperCase();

    const canAssign =
        selectedIssue &&
        ["OPEN", "ESCALATED"].includes(status);

    const canHumanResolve =
        selectedIssue && status === "HUMAN_ASSIGNED";

    const canAiResolve =
        selectedIssue &&
        role === "ADMIN" &&
        status === "AI_RESPONDED";

    return (
		<BankFlowLayout
		    navItems={navItems}
		    activePage="Requests & Issues"
		    onLogout={handleLogout}
		>
            <main className="support-management-page">

                <section className="support-management-header">
                    <div>
                        <span className="support-eyebrow">
                            SUPPORT OPERATIONS
                        </span>
                        <h1>Customer Support Management</h1>
                        <p>
                            Monitor, assign and manage customer support requests.
                        </p>
                    </div>

                    <button
                        type="button"
                        className="support-refresh-button"
                        onClick={fetchIssues}
                        disabled={loading}
                    >
                        <RefreshCw
                            size={16}
                            className={loading ? "support-spinning" : ""}
                        />
                        Refresh
                    </button>
                </section>

                <section className="support-summary-grid">
                    {[
                        {
                            label: "Total Issues",
                            value: counts.ALL,
                            icon: ClipboardList,
                            key: "ALL"
                        },
                        {
                            label: "Open",
                            value: counts.OPEN,
                            icon: AlertCircle,
                            key: "OPEN"
                        },
                        {
                            label: "In Progress",
                            value: counts.IN_PROGRESS,
                            icon: Clock3,
                            key: "IN_PROGRESS"
                        },
                        {
                            label: "Resolved",
                            value: counts.RESOLVED,
                            icon: CheckCircle2,
                            key: "RESOLVED"
                        }
                    ].map((item) => {
                        const Icon = item.icon;

                        return (
                            <button
                                type="button"
                                key={item.key}
                                className={`support-summary-card ${
                                    activeFilter === item.key ? "selected" : ""
                                }`}
                                onClick={() => setActiveFilter(item.key)}
                            >
                                <span className="support-summary-icon">
                                    <Icon size={21} />
                                </span>
                                <span className="support-summary-label">
                                    {item.label}
                                </span>
                                <strong>{item.value}</strong>
                            </button>
                        );
                    })}
                </section>

                <section className="support-management-panel">

                    <div className="support-panel-header">
                        <div>
                            <h2>Customer Requests</h2>
                            <p>Review and manage submitted support issues.</p>
                        </div>

                        <div className="support-search">
                            <Search size={17} />
                            <input
                                type="text"
                                placeholder="Search issue, customer or transaction..."
                                value={searchTerm}
                                onChange={(e) =>
                                    setSearchTerm(e.target.value)
                                }
                            />
                        </div>
                    </div>

                    {error ? (
                        <div className="support-state support-error">
                            <AlertCircle size={25} />
                            <p>{error}</p>
                            <button onClick={fetchIssues}>Try Again</button>
                        </div>
                    ) : loading ? (
                        <div className="support-state">
                            <RefreshCw
                                size={25}
                                className="support-spinning"
                            />
                            <p>Loading customer requests...</p>
                        </div>
                    ) : filteredIssues.length === 0 ? (
                        <div className="support-state">
                            <ClipboardList size={32} />
                            <h3>No issues found</h3>
                            <p>Try changing your filter or search term.</p>
                        </div>
                    ) : (
                        <div className="support-table-wrapper">
                            <table className="support-table">
                                <thead>
                                    <tr>
                                        <th>Issue Reference</th>
                                        <th>Category</th>
                                        <th>Priority</th>
                                        <th>Status</th>
                                        <th>Submitted</th>
                                        <th>Action</th>
                                    </tr>
                                </thead>

                                <tbody>
                                    {filteredIssues.map((issue) => (
                                        <tr key={issue.issueId}>
                                            <td>
                                                <strong>
                                                    {String(issue.issueId).slice(0, 13)}...
                                                </strong>
                                                <small>
                                                    Customer: {String(issue.customerId || "N/A").slice(0, 13)}...
                                                </small>
                                            </td>

                                            <td>{formatText(issue.category)}</td>

                                            <td>
                                                <span className={`support-priority ${
                                                    String(issue.priority || "").toLowerCase()
                                                }`}>
                                                    {formatText(issue.priority)}
                                                </span>
                                            </td>

                                            <td>
                                                <span className={`support-status ${
                                                    getStatusClass(issue.status)
                                                }`}>
                                                    {formatText(issue.status)}
                                                </span>
                                            </td>

                                            <td>{formatDate(issue.createdAt)}</td>

                                            <td>
                                                <button
                                                    type="button"
                                                    className="support-view-button"
                                                    onClick={() =>
                                                        setSelectedIssue(issue)
                                                    }
                                                >
                                                    View Details
                                                </button>
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </section>

                {selectedIssue && (
                    <div
                        className="support-modal-overlay"
                        onClick={() => {
                            if (!actionLoading) {
                                setSelectedIssue(null);
                                setActionError("");
                            }
                        }}
                    >
                        <section
                            className="support-details-modal"
                            onClick={(e) => e.stopPropagation()}
                        >
                            <div className="support-modal-header">
                                <div>
                                    <span className="support-eyebrow">
                                        ISSUE DETAILS
                                    </span>
                                    <h2>Support Request</h2>
                                </div>

                                <button
                                    type="button"
                                    className="support-close-button"
                                    onClick={() => {
                                        setSelectedIssue(null);
                                        setActionError("");
                                    }}
                                    disabled={actionLoading}
                                >
                                    <X size={20} />
                                </button>
                            </div>

                            <div className="support-detail-status">
                                <span className={`support-status ${
                                    getStatusClass(selectedIssue.status)
                                }`}>
                                    {formatText(selectedIssue.status)}
                                </span>

                                <span className={`support-priority ${
                                    String(selectedIssue.priority || "").toLowerCase()
                                }`}>
                                    {formatText(selectedIssue.priority)} Priority
                                </span>
                            </div>

                            <div className="support-detail-grid">
                                <div>
                                    <label>Issue ID</label>
                                    <p>{selectedIssue.issueId}</p>
                                </div>

                                <div>
                                    <label>Customer ID</label>
                                    <p>{selectedIssue.customerId}</p>
                                </div>

                                <div>
                                    <label>Transaction ID</label>
                                    <p>{selectedIssue.transactionId || "N/A"}</p>
                                </div>

                                <div>
                                    <label>Category</label>
                                    <p>{formatText(selectedIssue.category)}</p>
                                </div>

                                <div>
                                    <label>AI Confidence</label>
                                    <p>
                                        {selectedIssue.aiConfidence != null
                                            ? `${selectedIssue.aiConfidence}%`
                                            : "N/A"}
                                    </p>
                                </div>

                                <div>
                                    <label>Assigned Operator</label>
                                    <p>{selectedIssue.assignedOperator || "Unassigned"}</p>
                                </div>

                                <div>
                                    <label>Created At</label>
                                    <p>{formatDate(selectedIssue.createdAt)}</p>
                                </div>

                                <div>
                                    <label>Last Updated</label>
                                    <p>{formatDate(selectedIssue.updatedAt)}</p>
                                </div>
                            </div>

                            <div className="support-detail-description">
                                <label>Description</label>
                                <p>{selectedIssue.description || "No description available."}</p>
                            </div>

                            <div className="support-detail-description">
                                <label>Resolution Notes</label>
                                <p>{selectedIssue.resolutionNotes || "No resolution recorded yet."}</p>
                            </div>

                            {selectedIssue.resolutionType && (
                                <div className="support-detail-description">
                                    <label>Resolution Type</label>
                                    <p>{formatText(selectedIssue.resolutionType)}</p>
                                </div>
                            )}

                            {actionError && (
                                <div className="support-action-error">
                                    <AlertCircle size={16} />
                                    {actionError}
                                </div>
                            )}

                            <div className="support-workflow-actions">
                                {canAssign && (
                                    <button
                                        type="button"
                                        className="support-assign-button"
                                        onClick={handleAssign}
                                        disabled={actionLoading}
                                    >
                                        <UserCheck size={16} />
                                        Assign to Me
                                    </button>
                                )}

                                {(canHumanResolve || canAiResolve) && (
                                    <div className="support-resolution-form">
                                        <label>Resolution Notes</label>
                                        <textarea
                                            value={resolutionNotes}
                                            onChange={(e) =>
                                                setResolutionNotes(e.target.value)
                                            }
                                            placeholder="Enter resolution details..."
                                            rows={3}
                                        />

                                        {canHumanResolve && (
                                            <>
                                                <button
                                                    type="button"
                                                    className="support-resolve-button"
                                                    onClick={() =>
                                                        handleResolve("HUMAN_RESOLVED")
                                                    }
                                                    disabled={actionLoading}
                                                >
                                                    <CheckCircle2 size={16} />
                                                    Mark Human Resolved
                                                </button>

                                                <button
                                                    type="button"
                                                    className="support-unresolved-button"
                                                    onClick={() =>
                                                        handleResolve("UNRESOLVED")
                                                    }
                                                    disabled={actionLoading}
                                                >
                                                    Mark Unresolved
                                                </button>
                                            </>
                                        )}

                                        {canAiResolve && (
                                            <button
                                                type="button"
                                                className="support-resolve-button"
                                                onClick={() =>
                                                    handleResolve("AI_RESOLVED")
                                                }
                                                disabled={actionLoading}
                                            >
                                                <CheckCircle2 size={16} />
                                                Mark AI Resolved
                                            </button>
                                        )}
                                    </div>
                                )}

                                {actionLoading && (
                                    <p className="support-action-loading">
                                        Processing request...
                                    </p>
                                )}
                            </div>

                            <div className="support-modal-footer">
                                <MessageSquareText size={16} />
                                BankFlow Customer Support
                            </div>
                        </section>
                    </div>
                )}
            </main>
        </BankFlowLayout>
    );
};

export default CustomerSupportManagement;
