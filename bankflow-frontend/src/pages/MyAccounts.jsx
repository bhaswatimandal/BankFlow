
import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
    Wallet,
    Eye,
    EyeOff,
    CreditCard,
    ShieldCheck,
    RefreshCw
} from "lucide-react";

import { useAuth } from "../context/AuthContext";
import BankFlowLayout from "../components/BankFlowLayout";
import accountService from "../services/accountService";

import "./MyAccounts.css";

const MyAccounts = () => {
    const { logout, customerId } = useAuth();
    const navigate = useNavigate();

    const [accounts, setAccounts] = useState([]);
    const [selectedAccountId, setSelectedAccountId] = useState("");
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [showAccountNumbers, setShowAccountNumbers] = useState({});

    // Account opening states
    const [showOpenAccountForm, setShowOpenAccountForm] = useState(false);
    const [selectedAccountType, setSelectedAccountType] = useState("SAVINGS");
    const [openingAccount, setOpeningAccount] = useState(false);
    const [openAccountMessage, setOpenAccountMessage] = useState("");
    const [openAccountError, setOpenAccountError] = useState("");

    const totalBalance = useMemo(() => {
        return accounts.reduce(
            (total, account) => total + Number(account.balance || 0),
            0
        );
    }, [accounts]);

    const selectedAccount = accounts.find(
        (account) => account.accountId === selectedAccountId
    );

    const formatCurrency = (amount, currency = "INR") => {
        return new Intl.NumberFormat("en-IN", {
            style: "currency",
            currency: currency || "INR",
            minimumFractionDigits: 2
        }).format(Number(amount || 0));
    };

    const maskAccountNumber = (accountNumber) => {
        if (!accountNumber) return "Not available";

        const value = String(accountNumber);

        if (value.length <= 4) {
            return "•".repeat(value.length);
        }

        return `${"•".repeat(value.length - 4)}${value.slice(-4)}`;
    };

    const toggleAccountNumber = (accountId) => {
        setShowAccountNumbers((previous) => ({
            ...previous,
            [accountId]: !previous[accountId]
        }));
    };

    const fetchAccounts = async () => {
        if (!customerId) {
            setError("Customer information is unavailable.");
            setLoading(false);
            return;
        }

        try {
            setLoading(true);
            setError("");

            const response =
                await accountService.getAccountsByCustomerId(customerId);

            const customerAccounts = Array.isArray(response)
                ? response
                : [];

            setAccounts(customerAccounts);

            setSelectedAccountId((previousSelectedId) => {
                const accountStillExists = customerAccounts.some(
                    (account) => account.accountId === previousSelectedId
                );

                return accountStillExists
                    ? previousSelectedId
                    : customerAccounts[0]?.accountId || "";
            });
        } catch (err) {
            console.error("Failed to load customer accounts:", err);
            setError(
                err.response?.data?.message ||
                "Unable to load your accounts. Please try again."
            );
        } finally {
            setLoading(false);
        }
    };

    // Open a new account for the authenticated customer
    const handleOpenAccount = async (event) => {
        event.preventDefault();

        try {
            setOpeningAccount(true);
            setOpenAccountError("");
            setOpenAccountMessage("");

            await accountService.openAccount(selectedAccountType);

            setOpenAccountMessage(
                `${selectedAccountType} account opened successfully!`
            );

            setShowOpenAccountForm(false);

            await fetchAccounts();
        } catch (err) {
            console.error("Account opening failed:", err);

            setOpenAccountError(
                err.response?.data?.message ||
                "Unable to open your account. Please try again."
            );
        } finally {
            setOpeningAccount(false);
        }
    };

    useEffect(() => {
        fetchAccounts();
    }, [customerId]);

    const handleLogout = () => {
        logout();
        navigate("/login", { replace: true });
    };

    return (
        <BankFlowLayout
            navItems={[
                { label: "Dashboard", path: "/customer" },
                { label: "My Accounts", path: "/accounts" },
                { label: "Fund Transfer", path: "/transfer" }
            ]}
            activePage="My Accounts"
            onLogout={handleLogout}
        >
            <div className="my-accounts-page">

                {/* Page Header */}
                <div className="accounts-page-header">
                    <div>
                        <h1>My Accounts</h1>
                        <p>
                            View and manage all your BankFlow accounts in one place.
                        </p>
                    </div>

                    <div className="accounts-header-actions">
                        <button
                            type="button"
                            className="accounts-open-button"
                            onClick={() => {
                                setOpenAccountError("");
                                setOpenAccountMessage("");
                                setShowOpenAccountForm((previous) => !previous);
                            }}
                        >
                            + Open New Account
                        </button>

                        <button
                            type="button"
                            className="accounts-refresh-button"
                            onClick={fetchAccounts}
                            disabled={loading}
                        >
                            <RefreshCw size={16} />
                            Refresh
                        </button>
                    </div>
                </div>

                {/* Account Opening Form */}
                {showOpenAccountForm && (
                    <section className="open-account-panel">
                        <h2>Open a New Bank Account</h2>

                        <p>
                            Choose the type of account you want to open.
                        </p>

                        <form onSubmit={handleOpenAccount}>
                            <label htmlFor="accountType">
                                Account Type
                            </label>

                            <select
                                id="accountType"
                                value={selectedAccountType}
                                onChange={(event) =>
                                    setSelectedAccountType(event.target.value)
                                }
                                disabled={openingAccount}
                            >
                                <option value="SAVINGS">
                                    Savings Account
                                </option>

                                <option value="CURRENT">
                                    Current Account
                                </option>
                            </select>

                            <div className="open-account-actions">
                                <button
                                    type="submit"
                                    disabled={openingAccount}
                                >
                                    {openingAccount
                                        ? "Opening Account..."
                                        : "Confirm & Open Account"}
                                </button>

                                <button
                                    type="button"
                                    onClick={() =>
                                        setShowOpenAccountForm(false)
                                    }
                                    disabled={openingAccount}
                                >
                                    Cancel
                                </button>
                            </div>
                        </form>
                    </section>
                )}

                {/* Account Opening Feedback */}
                {openAccountMessage && (
                    <div className="account-success-message">
                        {openAccountMessage}
                    </div>
                )}

                {openAccountError && (
                    <div className="account-error-message">
                        {openAccountError}
                    </div>
                )}

                {/* Loading State */}
                {loading ? (
                    <div className="accounts-state-card">
                        <div className="accounts-loader"></div>
                        <p>Loading your accounts...</p>
                    </div>
                ) : error ? (
                    <div className="accounts-state-card accounts-error">
                        <p>{error}</p>

                        <button onClick={fetchAccounts}>
                            Try Again
                        </button>
                    </div>
                ) : accounts.length === 0 ? (
                    /* Empty Account State */
                    <div className="accounts-state-card">
                        <Wallet size={38} />

                        <h2>No Accounts Found</h2>

                        <p>
                            You currently do not have any accounts linked
                            to your profile. Open your first BankFlow account
                            to get started.
                        </p>

                        <button
                            type="button"
                            onClick={() => {
                                setOpenAccountError("");
                                setOpenAccountMessage("");
                                setShowOpenAccountForm(true);
                            }}
                        >
                            + Open Your First Account
                        </button>
                    </div>
                ) : (
                    <>
                        {/* Account Overview */}
                        <div className="accounts-overview-grid">

                            <div className="accounts-overview-card balance-overview">
                                <div className="overview-icon">
                                    <Wallet size={22} />
                                </div>

                                <div>
                                    <span>Total Balance</span>
                                    <h2>{formatCurrency(totalBalance)}</h2>
                                    <small>Across all your accounts</small>
                                </div>
                            </div>

                            <div className="accounts-overview-card">
                                <div className="overview-icon">
                                    <CreditCard size={22} />
                                </div>

                                <div>
                                    <span>Total Accounts</span>
                                    <h2>{accounts.length}</h2>
                                    <small>Accounts linked to your profile</small>
                                </div>
                            </div>

                            <div className="accounts-overview-card">
                                <div className="overview-icon">
                                    <ShieldCheck size={22} />
                                </div>

                                <div>
                                    <span>Active Accounts</span>

                                    <h2>
                                        {
                                            accounts.filter(
                                                (account) =>
                                                    account.status === "ACTIVE"
                                            ).length
                                        }
                                    </h2>

                                    <small>Currently active accounts</small>
                                </div>
                            </div>

                        </div>

                        {/* Account Cards */}
                        <section className="accounts-section">
                            <div className="accounts-section-heading">
                                <div>
                                    <h2>Your Accounts</h2>
                                    <p>Select an account to view its details.</p>
                                </div>
                            </div>

                            <div className="account-cards-grid">
                                {accounts.map((account, index) => (
                                    <div
                                        key={account.accountId}
                                        className={`account-display-card ${
                                            selectedAccountId === account.accountId
                                                ? "selected-account-card"
                                                : ""
                                        }`}
                                        onClick={() =>
                                            setSelectedAccountId(account.accountId)
                                        }
                                    >
                                        <div className="account-card-top">
                                            <div className="account-card-icon">
                                                <Wallet size={21} />
                                            </div>

                                            <span
                                                className={`account-status ${
                                                    account.status === "ACTIVE"
                                                        ? "status-active"
                                                        : "status-other"
                                                }`}
                                            >
                                                {account.status || "Status unavailable"}
                                            </span>
                                        </div>

                                        <div className="account-card-content">
                                            <span>
                                                BankFlow Account {index + 1}
                                            </span>

                                            <div className="account-number-row">
                                                <strong>
                                                    {showAccountNumbers[account.accountId]
                                                        ? account.accountNumber || "Not available"
                                                        : maskAccountNumber(account.accountNumber)}
                                                </strong>

                                                <button
                                                    type="button"
                                                    className="account-visibility-button"
                                                    title={
                                                        showAccountNumbers[account.accountId]
                                                            ? "Hide account number"
                                                            : "Show account number"
                                                    }
                                                    onClick={(event) => {
                                                        event.stopPropagation();
                                                        toggleAccountNumber(account.accountId);
                                                    }}
                                                >
                                                    {showAccountNumbers[account.accountId]
                                                        ? <EyeOff size={17} />
                                                        : <Eye size={17} />}
                                                </button>
                                            </div>

                                            <div className="account-card-balance">
                                                <small>Available Balance</small>

                                                <h2>
                                                    {formatCurrency(
                                                        account.balance,
                                                        account.currency
                                                    )}
                                                </h2>
                                            </div>
                                        </div>

                                        <div className="account-card-footer">
                                            <span>
                                                {account.currency || "INR"}
                                            </span>

                                            <span>
                                                {selectedAccountId === account.accountId
                                                    ? "Selected"
                                                    : "View Details →"}
                                            </span>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        </section>

                        {/* Selected Account Details */}
                        {selectedAccount && (
                            <section className="account-details-section">
                                <div className="accounts-section-heading">
                                    <div>
                                        <h2>Account Details</h2>
                                        <p>
                                            Information about your selected account.
                                        </p>
                                    </div>
                                </div>

                                <div className="account-details-card">
                                    <div className="account-detail-item">
                                        <span>Account Number</span>

                                        <strong>
                                            {showAccountNumbers[selectedAccount.accountId]
                                                ? selectedAccount.accountNumber || "Not available"
                                                : maskAccountNumber(selectedAccount.accountNumber)}
                                        </strong>
                                    </div>

                                    <div className="account-detail-item">
                                        <span>Account ID</span>
                                        <strong>{selectedAccount.accountId}</strong>
                                    </div>

                                    <div className="account-detail-item">
                                        <span>Account Balance</span>

                                        <strong>
                                            {formatCurrency(
                                                selectedAccount.balance,
                                                selectedAccount.currency
                                            )}
                                        </strong>
                                    </div>

                                    <div className="account-detail-item">
                                        <span>Currency</span>

                                        <strong>
                                            {selectedAccount.currency || "INR"}
                                        </strong>
                                    </div>

                                    <div className="account-detail-item">
                                        <span>Account Status</span>

                                        <strong>
                                            {selectedAccount.status || "Not available"}
                                        </strong>
                                    </div>
                                </div>
                            </section>
                        )}
                    </>
                )}
            </div>
        </BankFlowLayout>
    );
};

export default MyAccounts;
