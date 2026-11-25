
import { useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
    ArrowDownUp,
    ArrowLeft,
    ArrowRight,
    CalendarDays,
    CheckCircle2,
    Clock3,
    Eye,
    Filter,
    RefreshCw,
    Search,
    ShieldAlert,
    X,
    ArrowLeftRight,
    Wallet
} from "lucide-react";

import BankFlowLayout from "../components/BankFlowLayout";
import { useAuth } from "../context/AuthContext";
import transactionService from "../services/transactionService";

import "./AdminTransactions.css";

const ADMIN_NAV_ITEMS = [
    { label: "Dashboard", path: "/admin" },
    { label: "Customers", path: "/admin/customers" },
    { label: "Accounts", path: "/admin/accounts" },
    { label: "Transactions", path: "/admin/transactions" },
    { label: "Fraud & Security", path: "/admin/fraud" },
    { label: "Audit Logs", path: "/admin/audit-logs" },
    { label: "Settings", path: "/admin/settings" }
];

const STATUSES = ["PENDING", "PROCESSING", "COMPLETED", "FAILED"];
const TYPES = ["TRANSFER", "PAYMENT"];

const AdminTransactions = () => {
    const navigate = useNavigate();
    const { logout } = useAuth();

    const [transactions, setTransactions] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    const [page, setPage] = useState(0);
    const [size, setSize] = useState(10);
    const [totalElements, setTotalElements] = useState(0);
    const [totalPages, setTotalPages] = useState(0);

    const [status, setStatus] = useState("");
    const [type, setType] = useState("");
    const [minAmount, setMinAmount] = useState("");
    const [maxAmount, setMaxAmount] = useState("");
    const [searchTerm, setSearchTerm] = useState("");

    const [sortDirection, setSortDirection] = useState("desc");

    const [selectedTransaction, setSelectedTransaction] = useState(null);
    const [detailLoading, setDetailLoading] = useState(false);
    const [detailError, setDetailError] = useState("");

    const handleLogout = () => {
        logout();
        navigate("/login", { replace: true });
    };

    const fetchTransactions = useCallback(async () => {
        try {
            setLoading(true);
            setError("");

            const response = await transactionService.getAllTransactions({
                page,
                size,
                sortBy: "createdAt",
                sortDirection,
                status: status || undefined,
                type: type || undefined,
                minAmount: minAmount || undefined,
                maxAmount: maxAmount || undefined
            });

            // Supports both Spring Page responses and plain arrays.
            const records = Array.isArray(response)
                ? response
                : Array.isArray(response?.content)
                    ? response.content
                    : [];

            setTransactions(records);
            setTotalElements(
                Array.isArray(response)
                    ? response.length
                    : Number(response?.totalElements ?? records.length)
            );
            setTotalPages(
                Array.isArray(response)
                    ? (records.length > 0 ? 1 : 0)
                    : Number(response?.totalPages ?? 0)
            );
        } catch (err) {
            console.error("Failed to fetch admin transactions:", err);
            setTransactions([]);
            setTotalElements(0);
            setTotalPages(0);
            setError("Unable to load transactions. Please try again.");
        } finally {
            setLoading(false);
        }
    }, [page, size, sortDirection, status, type, minAmount, maxAmount]);

    useEffect(() => {
        fetchTransactions();
    }, [fetchTransactions]);

    const filteredTransactions = useMemo(() => {
        const search = searchTerm.trim().toLowerCase();

        if (!search) return transactions;

        return transactions.filter((transaction) =>
            [
                transaction.transactionId,
                transaction.sourceAccountId,
                transaction.destinationAccountId,
                transaction.sourceCustomerId,
                transaction.destinationCustomerId
            ].some((value) => String(value || "").toLowerCase().includes(search))
        );
    }, [transactions, searchTerm]);

    const pageMetrics = useMemo(() => ({
        completed: transactions.filter(
            (item) => item.status === "COMPLETED"
        ).length,
        pending: transactions.filter(
            (item) => item.status === "PENDING" || item.status === "PROCESSING"
        ).length,
        failed: transactions.filter(
            (item) => item.status === "FAILED"
        ).length
    }), [transactions]);

    const formatAmount = (amount, currency) => {
        if (amount === null || amount === undefined) return "—";

        const numericAmount = Number(amount);
        if (!Number.isFinite(numericAmount)) return "—";

        return new Intl.NumberFormat("en-IN", {
            style: "currency",
            currency: currency || "INR",
            maximumFractionDigits: 2
        }).format(numericAmount);
    };

    const formatDate = (date) => {
        if (!date) return "Not available";

        const parsedDate = new Date(date);
        if (Number.isNaN(parsedDate.getTime())) return "Not available";

        return parsedDate.toLocaleString("en-IN", {
            day: "2-digit",
            month: "short",
            year: "numeric",
            hour: "2-digit",
            minute: "2-digit"
        });
    };

    const shortenId = (value) => {
        if (!value) return "—";
        return `${String(value).slice(0, 8)}...`;
    };

    const openTransactionDetails = async (transactionId) => {
        try {
            setSelectedTransaction(null);
            setDetailError("");
            setDetailLoading(true);

            const response = await transactionService.getTransactionById(
                transactionId
            );

            setSelectedTransaction(response);
        } catch (err) {
            console.error("Failed to fetch transaction details:", err);
            setDetailError("Unable to load transaction details.");
        } finally {
            setDetailLoading(false);
        }
    };

    const closeDetails = () => {
        setSelectedTransaction(null);
        setDetailError("");
    };

    const resetFilters = () => {
        setStatus("");
        setType("");
        setMinAmount("");
        setMaxAmount("");
        setSearchTerm("");
        setPage(0);
    };

    const toggleSortDirection = () => {
        setSortDirection((current) => current === "desc" ? "asc" : "desc");
        setPage(0);
    };

    const changePageSize = (event) => {
        setSize(Number(event.target.value));
        setPage(0);
    };

    const getStatusClass = (value) => {
        switch (value) {
            case "COMPLETED":
                return "completed";
            case "PENDING":
                return "pending";
            case "PROCESSING":
                return "processing";
            case "FAILED":
                return "failed";
            default:
                return "unknown";
        }
    };

    return (
        <BankFlowLayout
            navItems={ADMIN_NAV_ITEMS}
            activePage="Transactions"
            onLogout={handleLogout}
        >
            <div className="admin-transactions-page">
                <section className="admin-transactions-header">
                    <div>
                        <span className="admin-transactions-eyebrow">
                            BANKFLOW ADMINISTRATION
                        </span>
                        <h1>Transaction Management</h1>
                        <p>
                            Monitor, review and inspect transactions across BankFlow.
                        </p>
                    </div>

                    <button
                        type="button"
                        className="admin-transactions-refresh"
                        onClick={fetchTransactions}
                        disabled={loading}
                    >
                        <RefreshCw
                            size={16}
                            className={loading ? "admin-transactions-spinning" : ""}
                        />
                        {loading ? "Loading..." : "Refresh"}
                    </button>
                </section>

                <section className="admin-transactions-metrics">
                    <div className="admin-transaction-metric">
                        <span className="admin-transaction-metric-icon blue">
                            <ArrowLeftRight size={21} />
                        </span>
                        <div>
                            <span>Total Transactions</span>
                            <strong>{totalElements}</strong>
                        </div>
                    </div>

                    <div className="admin-transaction-metric">
                        <span className="admin-transaction-metric-icon green">
                            <CheckCircle2 size={21} />
                        </span>
                        <div>
                            <span>Completed on Page</span>
                            <strong>{pageMetrics.completed}</strong>
                        </div>
                    </div>

                    <div className="admin-transaction-metric">
                        <span className="admin-transaction-metric-icon orange">
                            <Clock3 size={21} />
                        </span>
                        <div>
                            <span>Pending / Processing</span>
                            <strong>{pageMetrics.pending}</strong>
                        </div>
                    </div>

                    <div className="admin-transaction-metric">
                        <span className="admin-transaction-metric-icon red">
                            <ShieldAlert size={21} />
                        </span>
                        <div>
                            <span>Failed on Page</span>
                            <strong>{pageMetrics.failed}</strong>
                        </div>
                    </div>
                </section>

                <section className="admin-transactions-panel">
                    <div className="admin-transactions-panel-heading">
                        <div>
                            <h2>All Transactions</h2>
                            <p>
                                Review transaction activity and inspect individual records.
                            </p>
                        </div>
                        <span className="admin-transactions-count">
                            {totalElements} records
                        </span>
                    </div>

                    <div className="admin-transactions-filters">
                        <div className="admin-transactions-search">
                            <Search size={17} />
                            <input
                                type="text"
                                placeholder="Search transaction, account or customer ID..."
                                value={searchTerm}
                                onChange={(event) => setSearchTerm(event.target.value)}
                            />
                        </div>

                        <select
                            value={status}
                            onChange={(event) => {
                                setStatus(event.target.value);
                                setPage(0);
                            }}
                            aria-label="Filter by transaction status"
                        >
                            <option value="">All Statuses</option>
                            {STATUSES.map((item) => (
                                <option key={item} value={item}>{item}</option>
                            ))}
                        </select>

                        <select
                            value={type}
                            onChange={(event) => {
                                setType(event.target.value);
                                setPage(0);
                            }}
                            aria-label="Filter by transaction type"
                        >
                            <option value="">All Types</option>
                            {TYPES.map((item) => (
                                <option key={item} value={item}>{item}</option>
                            ))}
                        </select>
                    </div>

                    <div className="admin-transactions-amount-filters">
                        <div>
                            <label htmlFor="transaction-min-amount">Minimum amount</label>
                            <input
                                id="transaction-min-amount"
                                type="number"
                                min="0"
                                placeholder="Min amount"
                                value={minAmount}
                                onChange={(event) => setMinAmount(event.target.value)}
                            />
                        </div>

                        <div>
                            <label htmlFor="transaction-max-amount">Maximum amount</label>
                            <input
                                id="transaction-max-amount"
                                type="number"
                                min="0"
                                placeholder="Max amount"
                                value={maxAmount}
                                onChange={(event) => setMaxAmount(event.target.value)}
                            />
                        </div>

                        <button
                            type="button"
                            className="admin-transactions-apply"
                            onClick={() => {
                                if (
                                    minAmount !== "" &&
                                    maxAmount !== "" &&
                                    Number(minAmount) > Number(maxAmount)
                                ) {
                                    setError("Minimum amount cannot exceed maximum amount.");
                                    return;
                                }
                                setError("");
                                setPage(0);
                                fetchTransactions();
                            }}
                        >
                            <Filter size={15} />
                            Apply filters
                        </button>

                        <button
                            type="button"
                            className="admin-transactions-reset"
                            onClick={resetFilters}
                        >
                            <X size={15} />
                            Reset
                        </button>
                    </div>

                    {error && (
                        <div className="admin-transactions-error">
                            <span>{error}</span>
                            <button type="button" onClick={fetchTransactions}>
                                Retry
                            </button>
                        </div>
                    )}

                    {loading ? (
                        <div className="admin-transactions-state">
                            <RefreshCw className="admin-transactions-spinning" size={27} />
                            <p>Loading transaction records...</p>
                        </div>
                    ) : !error && filteredTransactions.length === 0 ? (
                        <div className="admin-transactions-state">
                            <Wallet size={35} />
                            <h3>
                                {transactions.length === 0
                                    ? "No transactions found"
                                    : "No matching transactions"}
                            </h3>
                            <p>
                                {transactions.length === 0
                                    ? "Transaction records will appear here when available."
                                    : "Try changing your search or filters."}
                            </p>
                        </div>
                    ) : !error ? (
                        <div className="admin-transactions-table-wrapper">
                            <table className="admin-transactions-table">
                                <thead>
                                    <tr>
                                        <th>Transaction</th>
                                        <th>Type</th>
                                        <th>Source Account</th>
                                        <th>Destination Account</th>
                                        <th>Amount</th>
                                        <th>Status</th>
                                        <th>
                                            <button
                                                type="button"
                                                className="admin-transactions-sort"
                                                onClick={toggleSortDirection}
                                            >
                                                Date
                                                <ArrowDownUp size={13} />
                                            </button>
                                        </th>
                                        <th>Details</th>
                                    </tr>
                                </thead>

                                <tbody>
                                    {filteredTransactions.map((transaction) => (
                                        <tr key={transaction.transactionId}>
                                            <td className="admin-transaction-id">
                                                {shortenId(transaction.transactionId)}
                                            </td>
                                            <td>
                                                <span className="admin-transaction-type">
                                                    {transaction.type || "—"}
                                                </span>
                                            </td>
                                            <td className="admin-transaction-account">
                                                {shortenId(transaction.sourceAccountId)}
                                            </td>
                                            <td className="admin-transaction-account">
                                                {shortenId(transaction.destinationAccountId)}
                                            </td>
                                            <td className="admin-transaction-amount">
                                                {formatAmount(
                                                    transaction.amount,
                                                    transaction.currency
                                                )}
                                            </td>
                                            <td>
                                                <span
                                                    className={`admin-transaction-status ${getStatusClass(
                                                        transaction.status
                                                    )}`}
                                                >
                                                    {transaction.status || "UNKNOWN"}
                                                </span>
                                            </td>
                                            <td className="admin-transaction-date">
                                                <CalendarDays size={13} />
                                                {formatDate(transaction.createdAt)}
                                            </td>
                                            <td>
                                                <button
                                                    type="button"
                                                    className="admin-transaction-view"
                                                    onClick={() => openTransactionDetails(
                                                        transaction.transactionId
                                                    )}
                                                    aria-label="View transaction details"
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
                    ) : null}

                    <div className="admin-transactions-pagination">
                        <div className="admin-transactions-page-size">
                            <label htmlFor="transaction-page-size">Rows per page</label>
                            <select
                                id="transaction-page-size"
                                value={size}
                                onChange={changePageSize}
                            >
                                <option value={10}>10</option>
                                <option value={20}>20</option>
                                <option value={50}>50</option>
                            </select>
                        </div>

                        <span>
                            Page {totalPages === 0 ? 0 : page + 1} of {totalPages}
                        </span>

                        <div className="admin-transactions-page-buttons">
                            <button
                                type="button"
                                onClick={() => setPage((current) => Math.max(0, current - 1))}
                                disabled={page === 0 || loading}
                                aria-label="Previous page"
                            >
                                <ArrowLeft size={16} />
                            </button>
                            <button
                                type="button"
                                onClick={() => setPage((current) => current + 1)}
                                disabled={totalPages === 0 || page + 1 >= totalPages || loading}
                                aria-label="Next page"
                            >
                                <ArrowRight size={16} />
                            </button>
                        </div>
                    </div>
                </section>

                {(selectedTransaction || detailLoading || detailError) && (
                    <div
                        className="admin-transaction-modal-backdrop"
                        onMouseDown={(event) => {
                            if (event.target === event.currentTarget) closeDetails();
                        }}
                    >
                        <section
                            className="admin-transaction-details"
                            role="dialog"
                            aria-modal="true"
                            aria-labelledby="admin-transaction-details-title"
                        >
                            <div className="admin-transaction-details-header">
                                <div>
                                    <span>TRANSACTION RECORD</span>
                                    <h2 id="admin-transaction-details-title">
                                        Transaction Details
                                    </h2>
                                </div>
                                <button
                                    type="button"
                                    onClick={closeDetails}
                                    aria-label="Close transaction details"
                                >
                                    <X size={19} />
                                </button>
                            </div>

                            {detailLoading ? (
                                <div className="admin-transactions-state">
                                    <RefreshCw
                                        className="admin-transactions-spinning"
                                        size={25}
                                    />
                                    <p>Loading transaction details...</p>
                                </div>
                            ) : detailError ? (
                                <div className="admin-transactions-error">
                                    {detailError}
                                </div>
                            ) : selectedTransaction ? (
                                <div className="admin-transaction-details-body">
                                    <div className="admin-transaction-detail-amount">
                                        <span>Transaction Amount</span>
                                        <strong>
                                            {formatAmount(
                                                selectedTransaction.amount,
                                                selectedTransaction.currency
                                            )}
                                        </strong>
                                        <span
                                            className={`admin-transaction-status ${getStatusClass(
                                                selectedTransaction.status
                                            )}`}
                                        >
                                            {selectedTransaction.status || "UNKNOWN"}
                                        </span>
                                    </div>

                                    <div className="admin-transaction-detail-grid">
                                        <div>
                                            <label>Transaction ID</label>
                                            <span>{selectedTransaction.transactionId || "—"}</span>
                                        </div>
                                        <div>
                                            <label>Transaction Type</label>
                                            <span>{selectedTransaction.type || "—"}</span>
                                        </div>
                                        <div>
                                            <label>Source Account ID</label>
                                            <span>{selectedTransaction.sourceAccountId || "—"}</span>
                                        </div>
                                        <div>
                                            <label>Destination Account ID</label>
                                            <span>{selectedTransaction.destinationAccountId || "—"}</span>
                                        </div>
                                        <div>
                                            <label>Source Customer ID</label>
                                            <span>{selectedTransaction.sourceCustomerId || "—"}</span>
                                        </div>
                                        <div>
                                            <label>Destination Customer ID</label>
                                            <span>{selectedTransaction.destinationCustomerId || "—"}</span>
                                        </div>
                                        <div>
                                            <label>Created At</label>
                                            <span>{formatDate(selectedTransaction.createdAt)}</span>
                                        </div>
                                        <div>
                                            <label>Currency</label>
                                            <span>{selectedTransaction.currency || "—"}</span>
                                        </div>
                                    </div>

                                    {selectedTransaction.failureReason && (
                                        <div className="admin-transaction-failure-reason">
                                            <strong>Failure Reason</strong>
                                            <p>{selectedTransaction.failureReason}</p>
                                        </div>
                                    )}
                                </div>
                            ) : null}
                        </section>
                    </div>
                )}
            </div>
        </BankFlowLayout>
    );
};

export default AdminTransactions;
