
import { useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
    ClipboardList,
    RefreshCw,
    Plus,
    Clock3,
    CheckCircle2,
    AlertCircle
} from "lucide-react";

import { useAuth } from "../context/AuthContext";
import BankFlowLayout from "../components/BankFlowLayout";
import customerIssueService from "../services/customerIssueService";

import "./CustomerIssues.css";

const PAGE_SIZE = 10;

const FILTERS = [
    { label: "All Issues", value: "ALL" },
    { label: "Open", value: "OPEN" },
    { label: "In Progress", value: "IN_PROGRESS" },
    { label: "Resolved", value: "RESOLVED" }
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

const formatStatus = (status = "") =>
    String(status).replaceAll("_", " ");

const formatCategory = (category = "") =>
    String(category).replaceAll("_", " ");

const formatDate = (date) => {
    if (!date) return "Date unavailable";

    const parsedDate = new Date(date);

    if (Number.isNaN(parsedDate.getTime())) {
        return "Date unavailable";
    }

    return parsedDate.toLocaleString("en-IN", {
        day: "2-digit",
        month: "short",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit"
    });
};

const getStatusClass = (status = "") => {
    const normalized = String(status).toUpperCase();

    if (RESOLVED_STATUSES.includes(normalized)) return "resolved";
    if (normalized === "OPEN") return "open";

    return "progress";
};

const CustomerIssues = () => {
    const { customerId, logout } = useAuth();
    const navigate = useNavigate();

    const [issues, setIssues] = useState([]);
    const [activeFilter, setActiveFilter] = useState("ALL");
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
	const [showIssueForm, setShowIssueForm] = useState(false);
	const [issueCategory, setIssueCategory] = useState("");
	const [issueDescription, setIssueDescription] = useState("");
	const [issueTransactionId, setIssueTransactionId] = useState("");
	const [submittingIssue, setSubmittingIssue] = useState(false);
	const [submitMessage, setSubmitMessage] = useState("");
    const fetchIssues = useCallback(async () => {
        if (!customerId) {
            setError("Customer information is unavailable.");
            setLoading(false);
            return;
        }

        try {
            setLoading(true);
            setError("");

            const response =
                await customerIssueService.getIssuesByCustomerId(
                    customerId,
                    0,
                    PAGE_SIZE
                );

            setIssues(response?.content || []);
        } catch (err) {
            console.error("Failed to load customer issues:", err);
            setError(
                "Unable to load your issues. Please try again."
            );
        } finally {
            setLoading(false);
        }
    }, [customerId]);

    useEffect(() => {
        fetchIssues();
    }, [fetchIssues]);

    const filteredIssues = useMemo(() => {
        return issues.filter((issue) => {
            const status = String(issue.status || "").toUpperCase();

            if (activeFilter === "ALL") return true;
            if (activeFilter === "OPEN") return status === "OPEN";

            if (activeFilter === "IN_PROGRESS") {
                return IN_PROGRESS_STATUSES.includes(status);
            }

            if (activeFilter === "RESOLVED") {
                return RESOLVED_STATUSES.includes(status);
            }

            return true;
        });
    }, [issues, activeFilter]);

    const counts = useMemo(() => ({
        ALL: issues.length,
        OPEN: issues.filter(
            (issue) => issue.status === "OPEN"
        ).length,
        IN_PROGRESS: issues.filter(
            (issue) =>
                IN_PROGRESS_STATUSES.includes(
                    String(issue.status || "").toUpperCase()
                )
        ).length,
        RESOLVED: issues.filter(
            (issue) =>
                RESOLVED_STATUSES.includes(
                    String(issue.status || "").toUpperCase()
                )
        ).length
    }), [issues]);
	const handleSubmitIssue = async (event) => {
	    event.preventDefault();

	    if (!customerId || !issueCategory || !issueDescription.trim()) {
	        setSubmitMessage("Please complete all required fields.");
	        return;
	    }

	    try {
	        setSubmittingIssue(true);
	        setSubmitMessage("");

	        await customerIssueService.createIssue({
	            customerId,
	            category: issueCategory,
	            description: issueDescription.trim(),
	            transactionId: issueTransactionId.trim() || null
	        });

	        setSubmitMessage("Your issue has been submitted successfully.");
	        setIssueCategory("");
	        setIssueDescription("");
	        setIssueTransactionId("");
	        setShowIssueForm(false);

	        await fetchIssues();
	    } catch (error) {
	        console.error("Issue submission failed:", error);
	        setSubmitMessage(
	            error.response?.data?.message ||
	            "Unable to submit your issue. Please try again."
	        );
	    } finally {
	        setSubmittingIssue(false);
	    }
	};
    const handleLogout = () => {
        logout();
        navigate("/login", { replace: true });
    };

    return (
        <BankFlowLayout
            activePage="Requests & Issues"
            onLogout={handleLogout}
        >
            <main className="customer-issues-page">

                <section className="customer-issues-header">
                    <div>
                        <span className="customer-issues-eyebrow">
                            CUSTOMER SUPPORT
                        </span>
                        <h1>My Issues</h1>
                        <p>
                            Track your requests and stay updated
                            on their resolution.
                        </p>
                    </div>

                    <div className="customer-issues-actions">
                        <button
                            type="button"
                            className="issues-refresh-button"
                            onClick={fetchIssues}
                            disabled={loading}
                        >
                            <RefreshCw
                                size={16}
                                className={loading ? "issues-spinning" : ""}
                            />
                            Refresh
                        </button>

						<button
						    type="button"
						    className="issues-create-button"
						    onClick={() => {
						        setShowIssueForm(true);
						        setSubmitMessage("");
						    }}
						>
						    <Plus size={17} />
						    Raise an Issue
						</button>
                    </div>
                </section>
				{showIssueForm && (
				    <section className="customer-issue-form">
				        <h2>Raise a Support Request</h2>

				        <form onSubmit={handleSubmitIssue}>
				            <label htmlFor="issueCategory">Issue Category</label>
				            <select
				                id="issueCategory"
				                value={issueCategory}
				                onChange={(e) => setIssueCategory(e.target.value)}
				                required
				            >
				                <option value="">Select a category</option>
				                <option value="SUSPECTED_FRAUD">Suspected Fraud</option>
				                <option value="FRAUD_BLOCK">Fraud Block</option>
				                <option value="TRANSACTION_FAILED">Transaction Failed</option>
				                <option value="TRANSACTION_PENDING">Transaction Pending</option>
				                <option value="TRANSACTION_NOT_RECEIVED">Transaction Not Received</option>
				                <option value="BALANCE_DISCREPANCY">Balance Discrepancy</option>
				                <option value="ACCOUNT_ISSUE">Account Issue</option>
				                <option value="NOTIFICATION_ISSUE">Notification Issue</option>
				                <option value="OTHER">Other</option>
				            </select>

				            <label htmlFor="issueTransactionId">
				                Related Transaction ID (Optional)
				            </label>
				            <input
				                id="issueTransactionId"
				                value={issueTransactionId}
				                onChange={(e) => setIssueTransactionId(e.target.value)}
				                placeholder="Enter transaction ID"
				            />

				            <label htmlFor="issueDescription">Description</label>
				            <textarea
				                id="issueDescription"
				                value={issueDescription}
				                onChange={(e) => setIssueDescription(e.target.value)}
				                placeholder="Describe your issue..."
				                maxLength={2000}
				                required
				            />

				            {submitMessage && <p>{submitMessage}</p>}

				            <button type="submit" disabled={submittingIssue}>
				                {submittingIssue ? "Submitting..." : "Submit Issue"}
				            </button>

				            <button
				                type="button"
				                onClick={() => setShowIssueForm(false)}
				            >
				                Cancel
				            </button>
				        </form>
				    </section>
				)}

                <section className="customer-issues-summary">
                    <div className="issues-summary-icon">
                        <ClipboardList size={23} />
                    </div>
                    <div>
                        <span>Total requests loaded</span>
                        <strong>{counts.ALL}</strong>
                    </div>
                </section>

                <section className="customer-issues-panel">

                    <div className="customer-issues-panel-heading">
                        <div>
                            <h2>Request History</h2>
                            <p>
                                View the latest updates on your support requests.
                            </p>
                        </div>
                    </div>

                    <div className="customer-issues-filters">
                        {FILTERS.map((filter) => (
                            <button
                                key={filter.value}
                                type="button"
                                className={
                                    activeFilter === filter.value
                                        ? "issues-filter active"
                                        : "issues-filter"
                                }
                                onClick={() => setActiveFilter(filter.value)}
                            >
                                {filter.label}
                                <span>{counts[filter.value]}</span>
                            </button>
                        ))}
                    </div>

                    {loading ? (
                        <div className="issues-state">
                            <RefreshCw className="issues-spinning" size={25} />
                            <p>Loading your requests...</p>
                        </div>
                    ) : error ? (
                        <div className="issues-state issues-error">
                            <AlertCircle size={27} />
                            <p>{error}</p>
                            <button onClick={fetchIssues}>
                                Try Again
                            </button>
                        </div>
                    ) : filteredIssues.length === 0 ? (
                        <div className="issues-state">
                            <ClipboardList size={34} />
                            <h3>No requests found</h3>
                            <p>
                                {activeFilter === "ALL"
                                    ? "You haven't submitted any support requests yet."
                                    : "There are no requests in this category."}
                            </p>
                        </div>
                    ) : (
                        <div className="customer-issues-list">
                            {filteredIssues.map((issue) => {
                                const status = String(
                                    issue.status || ""
                                ).toUpperCase();

                                return (
									<article
									    className="customer-issue-card"
									    key={issue.issueId}
									>
                                        <div className="customer-issue-icon">
                                            {RESOLVED_STATUSES.includes(status)
                                                ? <CheckCircle2 size={21} />
                                                : status === "OPEN"
                                                    ? <AlertCircle size={21} />
                                                    : <Clock3 size={21} />}
                                        </div>

                                        <div className="customer-issue-content">
                                            <div className="customer-issue-title-row">
                                                <h3>
                                                    {formatCategory(issue.category)}
                                                </h3>

                                                <span
                                                    className={`customer-issue-status ${getStatusClass(status)}`}
                                                >
                                                    {formatStatus(status)}
                                                </span>
                                            </div>

                                            <p className="customer-issue-reference">
                                                Reference: {issue.issueId}
                                            </p>

                                            <p className="customer-issue-description">
                                                {issue.description ||
                                                    "No description available."}
                                            </p>

                                            <div className="customer-issue-meta">
                                                <span>
                                                    Submitted: {formatDate(issue.createdAt)}
                                                </span>

                                                {issue.transactionId && (
                                                    <span>
                                                        Transaction: {issue.transactionId}
                                                    </span>
                                                )}
                                            </div>
                                        </div>
                                    </article>
                                );
                            })}
                        </div>
                    )}

                </section>
            </main>
        </BankFlowLayout>
    );
};

export default CustomerIssues;
