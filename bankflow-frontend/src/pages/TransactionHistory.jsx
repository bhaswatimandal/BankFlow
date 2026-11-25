
import React, { useCallback, useEffect, useMemo, useRef, useState } from "react";
import {
    ArrowDownLeft,
    ArrowLeft,
    ArrowUpRight,
    CalendarDays,
    CheckCircle2,
    Clock,
    Copy,
    CreditCard,
    Filter,
    RefreshCw,
    Search,
    X,
    AlertCircle,
    ChevronLeft,
    ChevronRight,
    ArrowDownUp
} from "lucide-react";

import { useLocation, useNavigate } from "react-router-dom";
import BankFlowLayout from "../components/BankFlowLayout";
import { useAuth } from "../context/AuthContext";
import authService from "../services/authService";
import transactionService from "../services/transactionService";
import "./TransactionHistory.css";

const PAGE_SIZE_OPTIONS = [10, 20, 50, 100];

const STATUS_OPTIONS = [
    "COMPLETED",
    "FAILED",
    "PROCESSING",
    "PENDING"
];

const SORT_OPTIONS = [
    { label: "Transaction date", value: "createdAt" },
    { label: "Amount", value: "amount" },
    { label: "Status", value: "status" },
    { label: "Type", value: "type" },
    { label: "Currency", value: "currency" }
];

const formatCurrency = (amount, currency = "INR") => {
    return new Intl.NumberFormat("en-IN", {
        style: "currency",
        currency,
        minimumFractionDigits: 2
    }).format(Number(amount || 0));
};

const formatDate = (date) => {
    if (!date) return "Date unavailable";

    return new Date(date).toLocaleDateString("en-IN", {
        day: "2-digit",
        month: "short",
        year: "numeric"
    });
};

const formatTime = (date) => {
    if (!date) return "";

    return new Date(date).toLocaleTimeString("en-IN", {
        hour: "2-digit",
        minute: "2-digit"
    });
};

const getMonthKey = (date) => {
    const parsedDate = new Date(date);

    return `${parsedDate.getFullYear()}-${String(
        parsedDate.getMonth() + 1
    ).padStart(2, "0")}`;
};

const getMonthLabel = (date) => {
    return new Date(date).toLocaleDateString("en-IN", {
        month: "long",
        year: "numeric"
    });
};

const getInitials = (value) => {
    if (!value) return "BF";

    return value
        .toString()
        .split(" ")
        .map((part) => part[0])
        .join("")
        .substring(0, 2)
        .toUpperCase();
};

const getStatusColor = (status) => {
    switch (status) {
        case "COMPLETED":
            return "success";
        case "FAILED":
            return "danger";
        case "PROCESSING":
        case "PENDING":
            return "warning";
        default:
            return "neutral";
    }
};

const TransactionHistory = () => {
    const { customerId, logout } = useAuth();
    const navigate = useNavigate();
    const location = useLocation();
	const [showFilters, setShowFilters] = useState(false);
    const [transactions, setTransactions] = useState([]);
    const [customerNames, setCustomerNames] = useState({});
    const customerNameCache = useRef(new Map());
    const [loading, setLoading] = useState(true);
    const [refreshing, setRefreshing] = useState(false);
    const [error, setError] = useState("");

    const [selectedTransaction, setSelectedTransaction] = useState(null);
    const [detailLoading, setDetailLoading] = useState(false);

    const [searchTerm, setSearchTerm] = useState("");
    const [status, setStatus] = useState("");
    const [type, setType] = useState("");
    const [minAmount, setMinAmount] = useState("");
    const [maxAmount, setMaxAmount] = useState("");

    const [sortBy, setSortBy] = useState("createdAt");
    const [sortDirection, setSortDirection] = useState("desc");

    const [page, setPage] = useState(0);
    const [size, setSize] = useState(10);
    const [totalPages, setTotalPages] = useState(0);
    const [totalElements, setTotalElements] = useState(0);
	
	const [activeTab, setActiveTab] = useState("all");
	const [dateFrom, setDateFrom] = useState("");
	const [dateTo, setDateTo] = useState("");

    const loadTransactions = useCallback(async (showRefresh = false) => {
        try {
            if (showRefresh) {
                setRefreshing(true);
            } else {
                setLoading(true);
            }

            setError("");

            const params = {
                page,
                size,
                sortBy,
                sortDirection
            };

            if (status) params.status = status;
            if (type) params.type = type;
            if (minAmount !== "") params.minAmount = minAmount;
            if (maxAmount !== "") params.maxAmount = maxAmount;

            const response =
                await transactionService.getAllTransactions(params);

            const content = response?.content || [];

            setTransactions(content);
            setTotalPages(response?.totalPages || 0);
            setTotalElements(response?.totalElements || 0);

            // Resolve each distinct customer only once and reuse cached names.
            const customerIds = [
                ...new Set(
                    content.flatMap((transaction) => [
                        transaction.sourceCustomerId,
                        transaction.destinationCustomerId
                    ]).filter(Boolean)
                )
            ];

            const missingCustomerIds = customerIds.filter(
                (id) => !customerNameCache.current.has(id)
            );

            const customerResults = await Promise.allSettled(
                missingCustomerIds.map(async (id) => {
                    const customer = await authService.getCustomerById(id);
                    return { id, name: customer?.customerName };
                })
            );

            customerResults.forEach((result) => {
                if (result.status === "fulfilled" && result.value.name) {
                    customerNameCache.current.set(
                        result.value.id,
                        result.value.name
                    );
                }
            });

            setCustomerNames(Object.fromEntries(customerNameCache.current));

        } catch (err) {
            console.error("Transaction history loading failed:", err);

            setError(
                err.response?.data?.message ||
                "Unable to load your transactions. Please try again."
            );

            setTransactions([]);
        } finally {
            setLoading(false);
            setRefreshing(false);
        }
    }, [
        page,
        size,
        sortBy,
        sortDirection,
        status,
        type,
        minAmount,
        maxAmount,
        customerId
    ]);

    useEffect(() => {
        loadTransactions();
    }, [loadTransactions]);


	const filteredTransactions = useMemo(() => {
	    const query = searchTerm.trim().toLowerCase();

	    return transactions.filter((transaction) => {
	        const matchesSearch = !query || [
	            transaction.transactionId,
	            transaction.sourceAccountId,
	            transaction.destinationAccountId,
	            transaction.type,
	            transaction.status,
	            transaction.amount,
	            customerNames[transaction.sourceCustomerId],
	            customerNames[transaction.destinationCustomerId]
	        ].some((value) =>
	            String(value ?? "").toLowerCase().includes(query)
	        );

	        const sourceId = transaction.sourceCustomerId;
	        const destinationId = transaction.destinationCustomerId;
	        const txType = String(transaction.type || "").toUpperCase();

	        let direction = "unknown";

	        if (customerId && sourceId && destinationId) {
	            if (destinationId === customerId && sourceId !== customerId) {
	                direction = "credit";
	            }

	            if (sourceId === customerId && destinationId !== customerId) {
	                direction = "debit";
	            }
	        }

	        if (["DEPOSIT", "CREDIT"].includes(txType)) direction = "credit";
	        if (["WITHDRAWAL", "DEBIT"].includes(txType)) direction = "debit";

	        const matchesTab =
	            activeTab === "all" ||
	            (activeTab === "credit" && direction === "credit") ||
	            (activeTab === "debit" && direction === "debit");

	        const transactionDate = transaction.createdAt
	            ? new Date(transaction.createdAt)
	            : null;

	        const fromDateValue = dateFrom
	            ? new Date(`${dateFrom}T00:00:00`)
	            : null;

	        const toDateValue = dateTo
	            ? new Date(`${dateTo}T23:59:59.999`)
	            : null;

	        const matchesDate =
	            (!fromDateValue ||
	                (transactionDate && transactionDate >= fromDateValue)) &&
	            (!toDateValue ||
	                (transactionDate && transactionDate <= toDateValue));

	        return matchesSearch && matchesTab && matchesDate;
	    });
	}, [
	    transactions,
	    searchTerm,
	    customerNames,
	    customerId,
	    activeTab,
	    dateFrom,
	    dateTo
	]);


    const groupedTransactions = useMemo(() => {
        const groups = {};

        filteredTransactions.forEach((transaction) => {
            if (!transaction.createdAt) return;

            const key = getMonthKey(transaction.createdAt);

            if (!groups[key]) {
                groups[key] = {
                    label: getMonthLabel(transaction.createdAt),
                    transactions: []
                };
            }

            groups[key].transactions.push(transaction);
        });

        return Object.entries(groups)
            .sort(([a], [b]) => b.localeCompare(a));
    }, [filteredTransactions]);

    const openTransactionDetails = async (transaction) => {
        setSelectedTransaction(transaction);

        try {
            setDetailLoading(true);

            const details =
                await transactionService.getTransactionById(
                    transaction.transactionId
                );

            setSelectedTransaction(details || transaction);

        } catch (err) {
            console.error("Transaction detail loading failed:", err);
            // Keep the list response visible if detail loading fails.
        } finally {
            setDetailLoading(false);
        }
    };

    useEffect(() => {
        const transactionId = location.state?.openTransactionId;

        if (!transactionId || loading) return;

        // Clear the navigation state so refresh/back navigation does not reopen this transaction.
        navigate(location.pathname, { replace: true, state: null });
        openTransactionDetails({ transactionId });
    }, [location.state, location.pathname, loading, navigate]);

    const closeTransactionDetails = () => {
        setSelectedTransaction(null);
    };

    const resetFilters = () => {
        setSearchTerm("");
        setStatus("");
        setType("");
        setMinAmount("");
        setMaxAmount("");
        setSortBy("createdAt");
        setSortDirection("desc");
        setPage(0);
    };

    const copyTransactionId = async (id) => {
        try {
            await navigator.clipboard.writeText(id);
        } catch (err) {
            console.error("Unable to copy transaction ID:", err);
        }
    };

    const getTransactionDirection = (transaction) => {
        const sourceCustomerId = transaction.sourceCustomerId;
        const destinationCustomerId = transaction.destinationCustomerId;

        if (customerId && sourceCustomerId && destinationCustomerId) {
            if (
                destinationCustomerId === customerId &&
                sourceCustomerId !== customerId
            ) {
                return "credit";
            }

            if (
                sourceCustomerId === customerId &&
                destinationCustomerId !== customerId
            ) {
                return "debit";
            }
        }

        const transactionType = String(transaction.type || "").toUpperCase();

        if (["DEPOSIT", "CREDIT"].includes(transactionType)) {
            return "credit";
        }

        if (["WITHDRAWAL", "DEBIT"].includes(transactionType)) {
            return "debit";
        }

        return "unknown";
    };

    const getCounterpartyName = (transaction) => {
        const direction = getTransactionDirection(transaction);

        if (direction === "debit") {
            return (
                customerNames[transaction.destinationCustomerId] ||
                "BankFlow Customer"
            );
        }

        if (direction === "credit") {
            return (
                customerNames[transaction.sourceCustomerId] ||
                "BankFlow Customer"
            );
        }

        return transaction.type || "Bank Transaction";
    };

    const renderAmount = (transaction) => {
        const direction = getTransactionDirection(transaction);

        return (
            <span
                className={`transaction-amount ${
                    direction === "credit"
                        ? "amount-credit"
                        : direction === "debit"
                            ? "amount-debit"
                            : "amount-neutral"
                }`}
            >
                {direction === "credit"
                    ? "+"
                    : direction === "debit"
                        ? "−"
                        : ""}
                {" "}
                {formatCurrency(
                    transaction.amount,
                    transaction.currency || "INR"
                )}
            </span>
        );
    };

    const renderTransactionRow = (transaction) => {
        const direction = getTransactionDirection(transaction);

        return (
            <button
                type="button"
                className="transaction-history-row"
                key={transaction.transactionId}
                onClick={() => openTransactionDetails(transaction)}
            >
                <span className={`transaction-avatar ${direction}`}>
                    {direction === "credit" ? (
                        <ArrowDownLeft size={21} />
                    ) : (
                        <ArrowUpRight size={21} />
                    )}
                </span>

                <span className="transaction-row-info">
                    <strong>
                        {getCounterpartyName(transaction)}
                    </strong>

                    <small>
                        {formatDate(transaction.createdAt)}
                        {" · "}
                        {formatTime(transaction.createdAt)}
                    </small>

					<small className={`transaction-row-status ${String(transaction.status || "").toLowerCase()}`}>
					    {transaction.status}
					</small>
                </span>

                <span className="transaction-row-right">
                    {renderAmount(transaction)}
                    <ChevronRight size={18} />
                </span>
            </button>
        );
    };
	const handleLogout = () => {
	    logout();
	    navigate("/login", { replace: true });
	};
    return (
		<BankFlowLayout
		    navItems={[
		        { label: "Dashboard", path: "/customer" },
		        { label: "My Accounts", path: "/accounts" },
		        { label: "Transactions", path: "/transactions" },
		        { label: "Fund Transfer", path: "/transfer" }
		    ]}
		    activePage="Transactions"
		    onLogout={handleLogout}
		>
            <main className="transaction-history-page">

                {!selectedTransaction ? (
                    <>
                        <div className="transaction-history-heading">
                            <div>
                                <h1>Transaction History</h1>
                                <p>
                                    All your banking activity in one place.
                                </p>
                            </div>

                            <button
                                type="button"
                                className="transaction-refresh-button"
                                onClick={() => loadTransactions(true)}
                                disabled={refreshing}
                            >
                                <RefreshCw
                                    size={17}
                                    className={refreshing ? "spin" : ""}
                                />
                                Refresh
                            </button>
                        </div>


						<div className="transaction-tabs" role="tablist" aria-label="Transaction direction">
						    <button
						        type="button"
						        role="tab"
						        aria-selected={activeTab === "all"}
						        className={activeTab === "all" ? "active" : ""}
						        onClick={() => setActiveTab("all")}
						    >
						        <CreditCard size={17} /> All Transactions
						    </button>

						    <button
						        type="button"
						        role="tab"
						        aria-selected={activeTab === "credit"}
						        className={activeTab === "credit" ? "active credit-tab" : "credit-tab"}
						        onClick={() => setActiveTab("credit")}
						    >
						        <ArrowDownLeft size={17} /> Money In
						    </button>

						    <button
						        type="button"
						        role="tab"
						        aria-selected={activeTab === "debit"}
						        className={activeTab === "debit" ? "active debit-tab" : "debit-tab"}
						        onClick={() => setActiveTab("debit")}
						    >
						        <ArrowUpRight size={17} /> Money Out
						    </button>
						</div>

						<section className="transaction-toolbar">
						<div className="transaction-search-box">
						    <Search size={18} />

						    <input
						        type="text"
						        placeholder="Search by transaction ID, account, amount or recipient..."
						        value={searchTerm}
						        onChange={(event) => setSearchTerm(event.target.value)}
						    />

						    {searchTerm && (
						        <button
						            type="button"
						            className="search-clear-button"
						            onClick={() => setSearchTerm("")}
						        >
						            <X size={15} />
						        </button>
						    )}

						    <button
						        type="button"
						        className="search-filter-button"
						        onClick={() => setShowFilters((current) => !current)}
						    >
						        <Filter size={17} />
						        Filters
						        <span>
						            {[status, type, minAmount, maxAmount, dateFrom, dateTo]
						                .filter(Boolean).length}
						        </span>
						    </button>
						</div>
						
						<button
						        type="button"
						        className="transaction-sort-order"
						        onClick={() => {
						            setSortDirection((current) =>
						                current === "asc" ? "desc" : "asc"
						            );
						            setPage(0);
						        }}
						    >
						        {sortDirection === "asc" ? "↑ ASC" : "↓ DESC"}
						    </button>
						
						</section>
						{showFilters && (
						    <>
						<section className="transaction-filter-strip">
						    <div className="filter-strip-heading">
						        <Filter size={16} />
						        <span>Filter by</span>
						    </div>
							
							<label className="filter-chip">
							    <span>Sort by</span>
							    <select
							        value={sortBy}
							        onChange={(event) => {
							            setSortBy(event.target.value);
							            setPage(0);
							        }}
							    >
							        {SORT_OPTIONS.map((option) => (
							            <option key={option.value} value={option.value}>
							                {option.label}
							            </option>
							        ))}
							    </select>
							</label>

						    <label className="filter-chip">
						        <span>Status</span>
						        <select
						            value={status}
						            onChange={(event) => {
						                setStatus(event.target.value);
						                setPage(0);
						            }}
						        >
						            <option value="">All</option>
						            {STATUS_OPTIONS.map((item) => (
						                <option key={item} value={item}>{item}</option>
						            ))}
						        </select>
						    </label>

						    <label className="filter-chip">
						        <span>Type</span>
						        <select
						            value={type}
						            onChange={(event) => {
						                setType(event.target.value);
						                setPage(0);
						            }}
						        >
						            <option value="">All</option>
						            <option value="TRANSFER">Transfer</option>
						            <option value="DEBIT">Debit</option>
						            <option value="CREDIT">Credit</option>
						        </select>
						    </label>

						    <label className="filter-chip amount-filter-chip">
						        <span>Min ₹</span>
						        <input
						            type="number"
						            min="0"
						            placeholder="0"
						            value={minAmount}
						            onChange={(event) => {
						                setMinAmount(event.target.value);
						                setPage(0);
						            }}
						        />
						    </label>

						    <label className="filter-chip amount-filter-chip">
						        <span>Max ₹</span>
						        <input
						            type="number"
						            min="0"
						            placeholder="Any"
						            value={maxAmount}
						            onChange={(event) => {
						                setMaxAmount(event.target.value);
						                setPage(0);
						            }}
						        />
						    </label>

						    <label className="filter-chip date-filter-chip">
						        <CalendarDays size={15} />
						        <span>From</span>
						        <input
						            type="date"
						            value={dateFrom}
						            max={dateTo || undefined}
						            onChange={(event) => setDateFrom(event.target.value)}
						        />
						    </label>

						    <label className="filter-chip date-filter-chip">
						        <span>To</span>
						        <input
						            type="date"
						            value={dateTo}
						            min={dateFrom || undefined}
						            onChange={(event) => setDateTo(event.target.value)}
						        />
						    </label>

						    <select
						        className="transaction-page-size"
						        value={size}
						        onChange={(event) => {
						            setSize(Number(event.target.value));
						            setPage(0);
						        }}
						    >
						        {PAGE_SIZE_OPTIONS.map((option) => (
						            <option key={option} value={option}>
						                {option} per page
						            </option>
						        ))}
						    </select>

						    <button
						        type="button"
						        className="transaction-reset-button"
						        onClick={resetFilters}
						    >
						        <X size={15} /> Clear all
						    </button>
						</section>

						{(status || type || minAmount || maxAmount || dateFrom || dateTo) && (
						    <div className="active-transaction-filters">
						        <span>Active:</span>

						        {status && (
						            <button type="button" onClick={() => setStatus("")}>
						                Status: {status} <X size={13} />
						            </button>
						        )}

						        {type && (
						            <button type="button" onClick={() => setType("")}>
						                Type: {type} <X size={13} />
						            </button>
						        )}

						        {minAmount && (
						            <button type="button" onClick={() => setMinAmount("")}>
						                Min: ₹{minAmount} <X size={13} />
						            </button>
						        )}

						        {maxAmount && (
						            <button type="button" onClick={() => setMaxAmount("")}>
						                Max: ₹{maxAmount} <X size={13} />
						            </button>
						        )}

						        {dateFrom && (
						            <button type="button" onClick={() => setDateFrom("")}>
						                From: {dateFrom} <X size={13} />
						            </button>
						        )}

						        {dateTo && (
						            <button type="button" onClick={() => setDateTo("")}>
						                To: {dateTo} <X size={13} />
						            </button>
						        )}
						    </div>
							
							
						)}
						    </>
						)}
                        {loading ? (
                            <div className="transaction-state">
                                <RefreshCw className="spin" size={28} />
                                <p>Loading your transactions...</p>
                            </div>
                        ) : error ? (
                            <div className="transaction-state transaction-error">
                                <AlertCircle size={28} />
                                <p>{error}</p>
                                <button onClick={() => loadTransactions()}>
                                    Try again
                                </button>
                            </div>
                        ) : groupedTransactions.length === 0 ? (
                            <div className="transaction-state">
                                <CreditCard size={34} />
                                <h3>No transactions found</h3>
                                <p>
                                    Try changing your filters or make a transaction.
                                </p>
                            </div>
                        ) : (
                            <div className="transaction-month-list">
                                {groupedTransactions.map(([key, group]) => (
                                    <section
                                        className="transaction-month-group"
                                        key={key}
                                    >
                                        <div className="transaction-month-heading">
                                            <CalendarDays size={18} />
                                            <h2>{group.label}</h2>
                                            <span>
                                                {group.transactions.length} transactions
                                            </span>
                                        </div>

                                        <div className="transaction-month-card">
                                            {group.transactions.map(
                                                renderTransactionRow
                                            )}
                                        </div>
                                    </section>
                                ))}
                            </div>
                        )}

                        {!loading && !error && totalPages > 0 && (
                            <div className="transaction-pagination">
                                <span>
                                    Showing page {page + 1} of {totalPages}
                                    {" · "}
                                    {totalElements} transactions
                                </span>

                                <div>
                                    <button
                                        type="button"
                                        disabled={page === 0}
                                        onClick={() =>
                                            setPage((current) =>
                                                Math.max(0, current - 1)
                                            )
                                        }
                                    >
                                        <ChevronLeft size={18} />
                                        Previous
                                    </button>

                                    <button
                                        type="button"
                                        disabled={page + 1 >= totalPages}
                                        onClick={() =>
                                            setPage((current) => current + 1)
                                        }
                                    >
                                        Next
                                        <ChevronRight size={18} />
                                    </button>
                                </div>
                            </div>
                        )}
                    </>
                ) : (
                    <section className="transaction-detail-page">
                        <button
                            type="button"
                            className="transaction-back-button"
                            onClick={closeTransactionDetails}
                        >
                            <ArrowLeft size={18} />
                            Back to transaction history
                        </button>

                        {detailLoading && (
                            <div className="transaction-detail-loading">
                                <RefreshCw className="spin" size={22} />
                                Loading transaction details...
                            </div>
                        )}

                        <div className="transaction-detail-card">
                            <div className="transaction-detail-summary">
                                <span className="transaction-detail-icon">
                                    {selectedTransaction.status === "COMPLETED"
                                        ? <CheckCircle2 size={32} />
                                        : selectedTransaction.status === "FAILED"
                                            ? <AlertCircle size={32} />
                                            : <Clock size={32} />
                                    }
                                </span>

                                {renderAmount(selectedTransaction)}

                                <h2>
                                    {selectedTransaction.type || "Bank Transfer"}
                                </h2>

                                <span
                                    className={`transaction-status-badge ${
                                        getStatusColor(selectedTransaction.status)
                                    }`}
                                >
                                    {selectedTransaction.status}
                                </span>

                                <p>
                                    {formatDate(selectedTransaction.createdAt)}
                                    {" · "}
                                    {formatTime(selectedTransaction.createdAt)}
                                </p>
                            </div>

                            <div className="transaction-detail-section">
                                <h3>Transaction details</h3>

                                <div className="transaction-detail-item">
                                    <span>Transaction ID</span>
                                    <div>
                                        <strong>
                                            {selectedTransaction.transactionId}
                                        </strong>
                                        <button
                                            type="button"
                                            title="Copy transaction ID"
                                            onClick={() =>
                                                copyTransactionId(
                                                    selectedTransaction.transactionId
                                                )
                                            }
                                        >
                                            <Copy size={15} />
                                        </button>
                                    </div>
                                </div>

                                <div className="transaction-detail-item">
                                    <span>Transaction type</span>
                                    <strong>
                                        {selectedTransaction.type || "—"}
                                    </strong>
                                </div>

                                <div className="transaction-detail-item">
                                    <span>Amount</span>
                                    <strong>
                                        {formatCurrency(
                                            selectedTransaction.amount,
                                            selectedTransaction.currency
                                        )}
                                    </strong>
                                </div>

                                <div className="transaction-detail-item">
                                    <span>Currency</span>
                                    <strong>
                                        {selectedTransaction.currency || "—"}
                                    </strong>
                                </div>

                                <div className="transaction-detail-item">
                                    <span>Status</span>
                                    <strong>
                                        {selectedTransaction.status || "—"}
                                    </strong>
                                </div>

                                <div className="transaction-detail-item">
                                    <span>Date and time</span>
                                    <strong>
                                        {formatDate(selectedTransaction.createdAt)}
                                        {" "}
                                        {formatTime(selectedTransaction.createdAt)}
                                    </strong>
                                </div>
                            </div>

                            <div className="transaction-detail-section">
                                <h3>Bank account details</h3>

                                <div className="transaction-detail-item">
                                    <span>Sender</span>
                                    <strong>
                                        {customerNames[selectedTransaction.sourceCustomerId] ||
                                            (selectedTransaction.sourceCustomerId === customerId
                                                ? "You"
                                                : "BankFlow Customer")}
                                    </strong>
                                </div>

                                <div className="transaction-detail-item">
                                    <span>Recipient</span>
                                    <strong>
                                        {customerNames[selectedTransaction.destinationCustomerId] ||
                                            (selectedTransaction.destinationCustomerId === customerId
                                                ? "You"
                                                : "BankFlow Customer")}
                                    </strong>
                                </div>

                                <div className="transaction-detail-item">
                                    <span>From account ID</span>
                                    <strong>
                                        {selectedTransaction.sourceAccountId || "—"}
                                    </strong>
                                </div>

                                <div className="transaction-detail-item">
                                    <span>To account ID</span>
                                    <strong>
                                        {selectedTransaction.destinationAccountId || "—"}
                                    </strong>
                                </div>
                            </div>

                            {selectedTransaction.status === "FAILED" && (
                                <div className="transaction-failure-notice">
                                    <AlertCircle size={20} />
                                    <div>
                                        <strong>Transaction failed</strong>
										<p>
										    {selectedTransaction.failureReason ||
										        "The transaction was not completed. Please contact customer support for assistance."}
										</p>
                                    </div>
                                </div>
                            )}
                        </div>
                    </section>
                )}
            </main>
        </BankFlowLayout>
    );
};

export default TransactionHistory;
