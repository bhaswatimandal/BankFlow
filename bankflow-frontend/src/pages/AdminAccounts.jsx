
import { useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
    Landmark,
    RefreshCw,
    Search,
    Wallet,
    CheckCircle2,
    PauseCircle,
    AlertCircle
} from "lucide-react";

import { useAuth } from "../context/AuthContext";
import BankFlowLayout from "../components/BankFlowLayout";
import accountService from "../services/accountService";

import "./AdminAccounts.css";

const ADMIN_NAV_ITEMS = [
    { label: "Dashboard", path: "/admin" },
    { label: "Customers", path: "/admin/customers" },
    { label: "Accounts", path: "/admin/accounts" },
    { label: "Transactions", path: "/admin/transactions" },
    { label: "Fraud Monitoring", path: "/admin/fraud" },
    { label: "Audit Logs", path: "/admin/audit-logs" },
    { label: "Settings", path: "/admin/settings" }
];

const formatCurrency = (amount, currency = "INR") => {
    const value = Number(amount || 0);

    return new Intl.NumberFormat("en-IN", {
        style: "currency",
        currency,
        maximumFractionDigits: 2
    }).format(value);
};

const maskAccountNumber = (accountNumber) => {
    if (!accountNumber) return "N/A";

    const value = String(accountNumber);

    return value.length <= 4
        ? value
        : `•••• •••• ${value.slice(-4)}`;
};

const formatDate = (date) => {
    if (!date) return "—";

    const parsedDate = new Date(date);

    if (Number.isNaN(parsedDate.getTime())) return "—";

    return parsedDate.toLocaleDateString("en-IN", {
        day: "2-digit",
        month: "short",
        year: "numeric"
    });
};

const AdminAccounts = () => {
    const { logout } = useAuth();
    const navigate = useNavigate();

    const [accounts, setAccounts] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [searchText, setSearchText] = useState("");
    const [statusFilter, setStatusFilter] = useState("ALL");
    const [typeFilter, setTypeFilter] = useState("ALL");

    const fetchAccounts = useCallback(async () => {
        setLoading(true);
        setError("");

        try {
            const response = await accountService.getAllAccounts();

            setAccounts(Array.isArray(response) ? response : []);
        } catch (err) {
            console.error("Admin accounts loading failed:", err);

            setAccounts([]);
            setError(
                err.response?.data?.message ||
                "Unable to load accounts. Please try again."
            );
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        fetchAccounts();
    }, [fetchAccounts]);

    const filteredAccounts = useMemo(() => {
        const search = searchText.trim().toLowerCase();

        return accounts.filter((account) => {
            const matchesSearch =
                !search ||
                String(account.accountNumber || "").toLowerCase().includes(search) ||
                String(account.accountId || "").toLowerCase().includes(search) ||
                String(account.customerId || "").toLowerCase().includes(search);

            const matchesStatus =
                statusFilter === "ALL" ||
                String(account.status || "").toUpperCase() === statusFilter;

            const matchesType =
                typeFilter === "ALL" ||
                String(account.accountType || "").toUpperCase() === typeFilter;

            return matchesSearch && matchesStatus && matchesType;
        });
    }, [accounts, searchText, statusFilter, typeFilter]);

    const summary = useMemo(() => ({
        total: accounts.length,
        active: accounts.filter(
            (account) => String(account.status).toUpperCase() === "ACTIVE"
        ).length,
        inactive: accounts.filter(
            (account) => String(account.status).toUpperCase() !== "ACTIVE"
        ).length,
        totalBalance: accounts.reduce(
            (total, account) => total + Number(account.balance || 0),
            0
        )
    }), [accounts]);

    const handleLogout = () => {
        logout();
        navigate("/login", { replace: true });
    };

    return (
        <BankFlowLayout
            navItems={ADMIN_NAV_ITEMS}
            activePage="Accounts"
            onLogout={handleLogout}
        >
            <div className="admin-accounts-page">
                <section className="admin-accounts-header">
                    <div>
                        <span className="admin-accounts-eyebrow">
                            BANKFLOW ADMINISTRATION
                        </span>
                        <h1>Account Management</h1>
                        <p>
                            Monitor and review all customer banking accounts
                            across the BankFlow platform.
                        </p>
                    </div>

                    <button
                        type="button"
                        className="admin-accounts-refresh"
                        onClick={fetchAccounts}
                        disabled={loading}
                    >
                        <RefreshCw
                            size={16}
                            className={loading ? "admin-accounts-spinning" : ""}
                        />
                        Refresh
                    </button>
                </section>

                <section className="admin-account-summary">
                    <div className="admin-account-summary-card">
                        <div className="admin-account-summary-icon purple">
                            <Landmark size={21} />
                        </div>
                        <div>
                            <span>Total Accounts</span>
                            <strong>{loading ? "—" : summary.total}</strong>
                        </div>
                    </div>

                    <div className="admin-account-summary-card">
                        <div className="admin-account-summary-icon green">
                            <CheckCircle2 size={21} />
                        </div>
                        <div>
                            <span>Active Accounts</span>
                            <strong>{loading ? "—" : summary.active}</strong>
                        </div>
                    </div>

                    <div className="admin-account-summary-card">
                        <div className="admin-account-summary-icon orange">
                            <PauseCircle size={21} />
                        </div>
                        <div>
                            <span>Other Statuses</span>
                            <strong>{loading ? "—" : summary.inactive}</strong>
                        </div>
                    </div>

                    <div className="admin-account-summary-card">
                        <div className="admin-account-summary-icon blue">
                            <Wallet size={21} />
                        </div>
                        <div>
                            <span>Combined Balance*</span>
                            <strong>
                                {loading
                                    ? "—"
                                    : formatCurrency(summary.totalBalance)}
                            </strong>
                        </div>
                    </div>
                </section>

                <section className="admin-accounts-table-section">
                    <div className="admin-accounts-table-heading">
                        <div>
                            <h2>All Accounts</h2>
                            <p>
                                {loading
                                    ? "Loading account records..."
                                    : `${filteredAccounts.length} of ${accounts.length} accounts`}
                            </p>
                        </div>
                    </div>

                    <div className="admin-accounts-filters">
                        <div className="admin-accounts-search">
                            <Search size={17} />
                            <input
                                type="text"
                                placeholder="Search account, account ID or customer ID"
                                value={searchText}
                                onChange={(event) =>
                                    setSearchText(event.target.value)
                                }
                            />
                        </div>

                        <select
                            value={statusFilter}
                            onChange={(event) =>
                                setStatusFilter(event.target.value)
                            }
                            aria-label="Filter by account status"
                        >
                            <option value="ALL">All statuses</option>
                            <option value="ACTIVE">Active</option>
                            <option value="INACTIVE">Inactive</option>
                            <option value="FROZEN">Frozen</option>
                            <option value="CLOSED">Closed</option>
                        </select>

                        <select
                            value={typeFilter}
                            onChange={(event) =>
                                setTypeFilter(event.target.value)
                            }
                            aria-label="Filter by account type"
                        >
                            <option value="ALL">All account types</option>
                            <option value="SAVINGS">Savings</option>
                            <option value="CURRENT">Current</option>
                        </select>
                    </div>

                    {error && (
                        <div className="admin-accounts-error">
                            <AlertCircle size={18} />
                            <span>{error}</span>
                            <button type="button" onClick={fetchAccounts}>
                                Retry
                            </button>
                        </div>
                    )}

                    <div className="admin-accounts-table-wrapper">
                        <table className="admin-accounts-table">
                            <thead>
                                <tr>
                                    <th>Account</th>
                                    <th>Customer ID</th>
                                    <th>Account Type</th>
                                    <th>Balance</th>
                                    <th>Status</th>
                                    <th>Opened On</th>
                                </tr>
                            </thead>

                            <tbody>
                                {loading ? (
                                    <tr>
                                        <td colSpan="6" className="admin-accounts-empty">
                                            Loading accounts...
                                        </td>
                                    </tr>
                                ) : error ? (
                                    <tr>
                                        <td colSpan="6" className="admin-accounts-empty">
                                            Account records could not be loaded.
                                        </td>
                                    </tr>
                                ) : filteredAccounts.length === 0 ? (
                                    <tr>
                                        <td colSpan="6" className="admin-accounts-empty">
                                            No matching accounts found.
                                        </td>
                                    </tr>
                                ) : (
                                    filteredAccounts.map((account) => (
                                        <tr key={account.accountId}>
                                            <td>
                                                <div className="admin-account-identity">
                                                    <div className="admin-account-row-icon">
                                                        <Landmark size={17} />
                                                    </div>
                                                    <div>
                                                        <strong>
                                                            {maskAccountNumber(account.accountNumber)}
                                                        </strong>
                                                        <span>
                                                            ID: {account.accountId}
                                                        </span>
                                                    </div>
                                                </div>
                                            </td>

                                            <td className="admin-account-customer-id">
                                                {account.customerId || "—"}
                                            </td>

                                            <td>
                                                <span className="admin-account-type">
                                                    {account.accountType || "—"}
                                                </span>
                                            </td>

                                            <td className="admin-account-balance">
                                                {formatCurrency(
                                                    account.balance,
                                                    account.currency || "INR"
                                                )}
                                            </td>

                                            <td>
                                                <span
                                                    className={`admin-account-status ${String(
                                                        account.status || ""
                                                    ).toLowerCase()}`}
                                                >
                                                    {account.status || "UNKNOWN"}
                                                </span>
                                            </td>

                                            <td>
                                                {formatDate(account.createdAt)}
                                            </td>
                                        </tr>
                                    ))
                                )}
                            </tbody>
                        </table>
                    </div>

                    <p className="admin-accounts-footnote">
                        * Combined balance is a simple total of the returned
                        account balances. It should not be interpreted as a
                        currency-converted portfolio value when accounts use
                        different currencies.
                    </p>
                </section>
            </div>
        </BankFlowLayout>
    );
};

export default AdminAccounts;
