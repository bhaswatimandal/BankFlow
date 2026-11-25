
import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import authService from "../services/authService";
import {
    Wallet,
    Landmark,
    ArrowDownLeft,
    ArrowUpRight,
    Eye,
    EyeOff,
    Send,
    UserPlus,
    Ticket,
    History,
    ArrowRight,
    ShieldAlert,
    ShieldCheck,
    CircleHelp,
    RefreshCw
} from "lucide-react";
import { useAuth } from "../context/AuthContext";
import BankFlowLayout from "../components/BankFlowLayout";

import accountService from "../services/accountService";
import transactionService from "../services/transactionService";
import customerIssueService from "../services/customerIssueService";

import "./CustomerDashboard.css";

const formatCurrency = (value) =>
    new Intl.NumberFormat("en-IN", {
        style: "currency",
        currency: "INR",
        minimumFractionDigits: 2
    }).format(Number(value || 0));

const CustomerDashboard = () => {
    const { logout, customerId, email } = useAuth();

    const displayName = email
        ? email.split("@")[0].replace(/[._-]/g, " ")
        : "Customer";

    const formattedName = displayName.replace(/\b\w/g, (char) =>
        char.toUpperCase()
    );

    const navigate = useNavigate();

    const [accounts, setAccounts] = useState([]);
    const [recentTransactions, setRecentTransactions] = useState([]);
    const [customerIssues, setCustomerIssues] = useState([]);
	const [customerNames, setCustomerNames] = useState({});
    const [accountLoading, setAccountLoading] = useState(true);
    const [transactionLoading, setTransactionLoading] = useState(true);
    const [issueLoading, setIssueLoading] = useState(true);

    const [accountError, setAccountError] = useState("");
    const [transactionError, setTransactionError] = useState("");
    const [issueError, setIssueError] = useState("");

    const [balanceVisible, setBalanceVisible] = useState(true);

    const [showIssueForm, setShowIssueForm] = useState(false);
    const [issueCategory, setIssueCategory] = useState("");
    const [issueDescription, setIssueDescription] = useState("");
    const [issueTransactionId, setIssueTransactionId] = useState("");
    const [submittingIssue, setSubmittingIssue] = useState(false);
    const [issueSubmitMessage, setIssueSubmitMessage] = useState("");

    const totalBalance = useMemo(
        () =>
            accounts.reduce(
                (total, account) => total + Number(account.balance || 0),
                0
            ),
        [accounts]
    );

    const openIssueCount = customerIssues.filter(
        (issue) => !["RESOLVED", "CLOSED"].includes(issue.status)
    ).length;

    const fetchCustomerIssues = async () => {
        if (!customerId) {
            setIssueError("Customer ID not available.");
            setIssueLoading(false);
            return;
        }

        try {
            setIssueError("");

            const response =
                await customerIssueService.getIssuesByCustomerId(
                    customerId,
                    0,
                    10
                );

            setCustomerIssues(response.content || []);
        } catch (error) {
            console.error("Failed to load customer issues:", error);
            setIssueError("Unable to load customer issues.");
        } finally {
            setIssueLoading(false);
        }
    };

    useEffect(() => {
        const fetchDashboardData = async () => {
            if (!customerId) {
                setAccountError("Customer ID not available.");
                setAccountLoading(false);
                setTransactionLoading(false);
                setIssueLoading(false);
                return;
            }

            let customerAccounts = [];

            try {
                setAccountError("");

                const response =
                    await accountService.getAccountsByCustomerId(customerId);

                customerAccounts = Array.isArray(response) ? response : [];
                setAccounts(customerAccounts);
            } catch (error) {
                console.error("Failed to load accounts:", error);
                setAccountError("Unable to load accounts.");
            } finally {
                setAccountLoading(false);
            }

            try {
                setTransactionError("");

                const accountIds = customerAccounts.map(
                    (account) => account.accountId
                );

                if (accountIds.length > 0) {
                    const response =
                        await transactionService.getRecentTransactions(
                            accountIds,
                            10
                        );

                    const transactions = Array.isArray(response)
                        ? response
                        : Array.isArray(response?.content)
                            ? response.content
                            : [];

                    setRecentTransactions(transactions);
					const customerIds = [
					    ...new Set(
					        transactions.flatMap((transaction) => [
					            transaction.sourceCustomerId,
					            transaction.destinationCustomerId
					        ]).filter(Boolean)
					    )
					];

					const customerResults = await Promise.allSettled(
					    customerIds.map(async (id) => {
					        const customer = await authService.getCustomerById(id);

					        return {
					            id,
					            name: customer?.customerName
					        };
					    })
					);

					const names = {};

					customerResults.forEach((result) => {
					    if (result.status === "fulfilled" && result.value.name) {
					        names[result.value.id] = result.value.name;
					    }
					});

					setCustomerNames(names);
                } else {
                    setRecentTransactions([]);
                }
            } catch (error) {
                console.error("Failed to load recent transactions:", error);
                setTransactionError("Unable to load recent transactions.");
            } finally {
                setTransactionLoading(false);
            }

            await fetchCustomerIssues();
        };

        fetchDashboardData();
    }, [customerId]);
	
	const getTransactionDirection = (transaction) => {
	    if (
	        transaction.destinationCustomerId === customerId &&
	        transaction.sourceCustomerId !== customerId
	    ) {
	        return "credit";
	    }

	    if (
	        transaction.sourceCustomerId === customerId &&
	        transaction.destinationCustomerId !== customerId
	    ) {
	        return "debit";
	    }

	    const type = String(transaction.type || "").toUpperCase();

	    if (["DEPOSIT", "CREDIT"].includes(type)) return "credit";
	    if (["WITHDRAWAL", "DEBIT"].includes(type)) return "debit";

	    return "unknown";
	};

	const getCounterpartyName = (transaction, direction) => {
	    if (direction === "credit") {
	        return `From ${
	            customerNames[transaction.sourceCustomerId] || "BankFlow Customer"
	        }`;
	    }

	    if (direction === "debit") {
	        return `To ${
	            customerNames[transaction.destinationCustomerId] || "BankFlow Customer"
	        }`;
	    }

	    return transaction.type || "Bank Transaction";
	};

    const handleLogout = () => {
        logout();
        navigate("/login", { replace: true });
    };

    const scrollToSection = (sectionId) => {
        document.getElementById(sectionId)?.scrollIntoView({
            behavior: "smooth",
            block: "start"
        });
    };

    const handleSubmitIssue = async (event) => {
        event.preventDefault();

        if (!customerId || !issueCategory || !issueDescription.trim()) {
            setIssueSubmitMessage("Please complete all required fields.");
            return;
        }

        const issueRequest = {
            customerId,
            category: issueCategory,
            description: issueDescription.trim(),
            transactionId: issueTransactionId.trim() || null
        };

        try {
            setSubmittingIssue(true);
            setIssueSubmitMessage("");

            await customerIssueService.createIssue(issueRequest);

            setIssueSubmitMessage(
                "Your issue has been submitted successfully."
            );

            setIssueCategory("");
            setIssueDescription("");
            setIssueTransactionId("");
            setShowIssueForm(false);

            setIssueLoading(true);
            await fetchCustomerIssues();
        } catch (error) {
            console.error("Issue submission failed:", error);

            setIssueSubmitMessage(
                error.response?.data?.message ||
                "Unable to submit your issue. Please try again."
            );
        } finally {
            setSubmittingIssue(false);
        }
    };

	const chartData = useMemo(() => {
	    const today = new Date();

	    // Build exactly five calendar days, including days with zero transactions.
	    const lastFiveDays = Array.from({ length: 5 }, (_, index) => {
	        const date = new Date(today);
	        date.setHours(0, 0, 0, 0);
	        date.setDate(today.getDate() - (4 - index));

	        const dateKey = [
	            date.getFullYear(),
	            String(date.getMonth() + 1).padStart(2, "0"),
	            String(date.getDate()).padStart(2, "0")
	        ].join("-");

	        return {
	            dateKey,
	            label: date.toLocaleDateString("en-IN", {
	                day: "2-digit",
	                month: "short"
	            }),
	            count: 0
	        };
	    });

	    const countsByDate = new Map(
	        lastFiveDays.map((day) => [day.dateKey, day])
	    );

	    recentTransactions.forEach((transaction) => {
	        if (!transaction.createdAt) return;

	        const transactionDate = new Date(transaction.createdAt);

	        if (Number.isNaN(transactionDate.getTime())) return;

	        const dateKey = [
	            transactionDate.getFullYear(),
	            String(transactionDate.getMonth() + 1).padStart(2, "0"),
	            String(transactionDate.getDate()).padStart(2, "0")
	        ].join("-");

	        const day = countsByDate.get(dateKey);

	        if (day) {
	            day.count += 1;
	        }
	    });

	    return lastFiveDays.map(({ dateKey, label, count }) => ({
	        dateKey,
	        label,
	        count
	    }));
	}, [recentTransactions]);

	const maxChartValue = Math.max(
	    ...chartData.map((day) => day.count),
	    1
	);

    const navItems = [
        { label: "Dashboard", path: "/customer" },
        { label: "Accounts", path: "/accounts" },
        { label: "Transactions", path: "/transactions" },
        { label: "Fund Transfer", path: "/transfer" },
        { label: "Requests & Issues", path: "/customer#customer-support" },
        { label: "AI Assistant", path: "/customer/ai-assistant" },
        { label: "Settings", path: "/customer" }
    ];

    return (
        <BankFlowLayout
            navItems={navItems}
            activePage="Dashboard"
            onLogout={handleLogout}
        >
            <div className="customer-dashboard">

                {/* Welcome section */}
                <section className="customer-welcome">
                    <div>
                        <h1>Welcome back, {formattedName} 👋</h1>
                        <p>
                            Here's your banking overview and recent activity.
                        </p>
                    </div>

                    <div className="customer-welcome-date">
                        <ShieldCheck size={17} />
                        Secure Banking
                    </div>
                </section>

                {/* Summary cards */}
                <section className="customer-summary-grid">

                    <article className="customer-summary-card balance-summary">
                        <div className="summary-icon purple-icon">
                            <Wallet size={25} />
                        </div>

                        <div className="summary-content">
                            <span>Total Balance</span>
                            <strong>
                                {accountLoading
                                    ? "Loading..."
                                    : accountError
                                        ? "--"
                                        : balanceVisible
                                            ? formatCurrency(totalBalance)
                                            : "••••••••"}
                            </strong>
                        </div>

                        <button
                            type="button"
                            className="balance-visibility"
                            onClick={() => setBalanceVisible(!balanceVisible)}
                            aria-label="Toggle balance visibility"
                        >
                            {balanceVisible
                                ? <Eye size={19} />
                                : <EyeOff size={19} />}
                        </button>
                    </article>

					<article
					    className="customer-summary-card accounts-summary"
					    onClick={() => navigate("/accounts")}
					    role="button"
					    tabIndex={0}
					    onKeyDown={(e) => {
					        if (e.key === "Enter" || e.key === " ") {
					            e.preventDefault();
					            navigate("/accounts");
					        }
					    }}
					>
                        <div className="summary-icon blue-icon">
                            <Landmark size={25} />
                        </div>

                        <div className="summary-content">
                            <span>My Accounts</span>
							
                            <strong>
                                {accountLoading ? "..." : accountError ? "--" : accounts.length}
                            </strong>
                        </div>
                    </article>

					<button
					    type="button"
					    className="customer-summary-card issues-summary"
					    onClick={() => navigate("/customer/issues")}
					    aria-label="View customer issues"
					>
					    <div className="summary-icon green-icon">
					        <Ticket size={25} />
					    </div>

					    <div className="summary-content">
					        <span>Open Issues</span>
					        <strong>
					            {issueLoading ? "..." : issueError ? "--" : openIssueCount}
					        </strong>
					    </div>
					</button>
                </section>

                {/* Main dashboard grid */}
                <section className="customer-main-grid">

                    {/* Account card */}
                    <article className="primary-account-card" id="accounts">
                        <div className="primary-account-top">
                            <div>
                                <span className="primary-account-label">
                                    Primary Account
                                </span>
                                <span className="account-status">Active</span>
                            </div>

                            <Wallet size={25} />
                        </div>

                        <p className="primary-account-number">
                            {accounts[0]?.accountNumber
                                ? `Account •••• ${String(accounts[0].accountNumber).slice(-4)}`
                                : "Your BankFlow Account"}
                        </p>

                        <div className="primary-account-balance">
                            <span>Available Balance</span>
                            <strong>
                                {accountLoading
                                    ? "Loading..."
                                    : accountError
                                        ? "--"
                                        : balanceVisible
                                            ? formatCurrency(totalBalance)
                                            : "••••••••"}
                            </strong>
                        </div>

                        {accounts.length > 1 && (
                            <span className="primary-account-footnote">
                                Combined balance across {accounts.length} accounts
                            </span>
                        )}
                    </article>

                    {/* Quick actions */}
                    <article className="customer-panel quick-actions-panel" id="quick-actions">
                        <div className="customer-panel-heading">
                            <div>
                                <h2>Quick Actions</h2>
                                <p>Access your banking services</p>
                            </div>
                        </div>

                        <div className="quick-actions-grid">
                            <button
                                type="button"
                                className="quick-action-item action-purple"
                                onClick={() => navigate("/transfer")}
                            >
                                <span><Send size={23} /></span>
                                <strong>Fund Transfer</strong>
                            </button>

                            <button
                                type="button"
                                className="quick-action-item action-blue"
                                onClick={() => navigate("/accounts")}
                            >
                                <span><UserPlus size={23} /></span>
                                <strong>My Accounts</strong>
                            </button>

							<button
							    type="button"
							    className="quick-action-item action-orange"
							    onClick={() => navigate("/customer/issues")}
							>
							    <span><Ticket size={23} /></span>
							    <strong>My Issues</strong>
							</button>
							<button
							    type="button"
							    className="quick-action-item action-indigo"
							    onClick={() => navigate("/fraud-alerts")}
							>
							    <span><ShieldAlert size={23} /></span>
							    <strong>Fraud Alerts</strong>
							</button>
                            <button
                                type="button"
                                className="quick-action-item action-indigo"
                                onClick={() => navigate("/transactions")}
                            >
                                <span><History size={23} /></span>
                                <strong>Transaction History</strong>
                            </button>
                        </div>
                    </article>

                    {/* Transaction activity chart */}
                    <article className="customer-panel transaction-chart-panel">
                        <div className="customer-panel-heading">
                            <div>
                                <h2>Transaction Activity</h2>
                                <p>Recent transaction volume</p>
                            </div>
                            <span className="chart-period-label">Recent activity</span>
                        </div>

                        {transactionLoading ? (
                            <div className="customer-empty-state">
                                Loading transaction activity...
                            </div>
                        ) : transactionError ? (
                            <div className="customer-error-state">
                                {transactionError}
                            </div>
                        ) : (
                            <div className="customer-chart">
                                <div className="chart-y-axis">
                                    <span>{maxChartValue}</span>
                                    <span>{Math.ceil(maxChartValue / 2)}</span>
                                    <span>0</span>
                                </div>

                                <div className="chart-bars">
                                    {chartData.map(({ dateKey, label, count }) => (
                                        <div className="chart-bar-column" key={dateKey}>
                                            <div className="chart-bar-track">
                                                <div
                                                    className={`chart-bar ${count === 0 ? "zero-activity" : ""}`}
                                                    style={{
                                                        height: count === 0
                                                            ? "0%"
                                                            : `${Math.max((count / maxChartValue) * 100, 8)}%`
                                                    }}
                                                    title={`${count} transaction(s)`}
                                                />
                                            </div>
                                            <span>{label}</span>
                                        </div>
                                    ))}
                                </div>
                            </div>
                        )}
                    </article>

                    {/* Recent transactions */}
                    <article className="customer-panel recent-transactions-panel" id="transactions">
                        <div className="customer-panel-heading">
                            <div>
                                <h2>Recent Transactions</h2>
                                <p>Your latest banking activity</p>
                            </div>

                            <button
                                type="button"
                                className="recent-count"
                                onClick={() => navigate("/transactions")}
                            >
                                View All
                                <ArrowRight size={15} />
                            </button>
                        </div>

                        {transactionLoading ? (
                            <div className="customer-empty-state">
                                Loading transactions...
                            </div>
                        ) : transactionError ? (
                            <div className="customer-error-state">
                                {transactionError}
                            </div>
                        ) : recentTransactions.length === 0 ? (
                            <div className="customer-empty-state">
                                <History size={30} />
                                <strong>No transactions yet</strong>
                                <span>Your recent transactions will appear here.</span>
                            </div>
                        ) : (
                            <div className="recent-transaction-list">

							{recentTransactions.slice(0, 3).map((transaction) => {
							    const direction = getTransactionDirection(transaction);
							    const isCredit = direction === "credit";
							    const isDebit = direction === "debit";

							    const status = String(transaction.status || "UNKNOWN").toLowerCase();

							    return (
									<div
									    className="recent-transaction-row"
									    key={transaction.transactionId}
									>
							            <div className={`transaction-direction-icon ${
							                isCredit ? "credit-direction" : "debit-direction"
							            }`}>
							                {isCredit
							                    ? <ArrowDownLeft size={20} />
							                    : <ArrowUpRight size={20} />}
							            </div>

							            <div className="transaction-main-details">
							                <strong>
							                    {getCounterpartyName(transaction, direction)}
							                </strong>

							                <small>
							                    {transaction.createdAt
							                        ? new Date(transaction.createdAt).toLocaleString("en-IN")
							                        : "Date unavailable"}
							                </small>

							                <span className={`transaction-status status-${status}`}>
							                    {transaction.status || "UNKNOWN"}
							                </span>
							            </div>

							            <div className="transaction-amount-details">
							                <strong className={
							                    isCredit
							                        ? "credit-amount"
							                        : isDebit
							                            ? "debit-amount"
							                            : ""
							                }>
							                    {isCredit ? "+" : isDebit ? "−" : ""}
							                    {" "}
							                    {formatCurrency(transaction.amount)}
							                </strong>
							            </div>
										</div>
							    );
							})}

                            </div>
                        )}
                    </article>

                </section>

                <footer className="customer-dashboard-footer">
                    © 2026 BankFlow Digital Banking Platform
                    <span>Secure • Reliable • Built for you</span>
                </footer>

            </div>
        </BankFlowLayout>
    );
};

export default CustomerDashboard;
