import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
    Users,
    Landmark,
    ArrowLeftRight,
    ShieldAlert,
    ClipboardList,
    Settings,
    ArrowUpRight,
    RefreshCw,
    ShieldCheck
} from "lucide-react";

import { useAuth } from "../context/AuthContext";
import BankFlowLayout from "../components/BankFlowLayout";
import dashboardService from "../services/dashboardService";
import customerService from "../services/customerService";
import accountService from "../services/accountService";

import "./AdminDashboard.css";

const ADMIN_NAV_ITEMS = [
    { label: "Dashboard", path: "/admin" },
    { label: "Customers", path: "/admin/customers" },
    { label: "Accounts", path: "/admin/accounts" },
    { label: "Transactions", path: "/admin/transactions" },
    { label: "Fraud Monitoring", path: "/admin/fraud" },
    { label: "Audit Logs", path: "/admin/audit-logs" },
    { label: "Settings", path: "/admin/settings" }
];

const ADMIN_QUICK_LINKS = [
    {
        title: "Customer Management",
        description: "View and manage registered customers.",
        path: "/admin/customers",
        Icon: Users,
        tone: "admin-action-blue"
    },
    {
        title: "Account Management",
        description: "Review customer banking accounts.",
        path: "/admin/accounts",
        Icon: Landmark,
        tone: "admin-action-purple"
    },
    {
        title: "Transaction Monitoring",
        description: "Review processed banking transactions.",
        path: "/admin/transactions",
        Icon: ArrowLeftRight,
        tone: "admin-action-green"
    },
    {
        title: "Fraud Monitoring",
        description: "Review fraud decisions and alerts.",
        path: "/admin/fraud",
        Icon: ShieldAlert,
        tone: "admin-action-orange"
    },
    {
        title: "Audit Logs",
        description: "Review recorded system activity.",
        path: "/admin/audit-logs",
        Icon: ClipboardList,
        tone: "admin-action-indigo"
    },
    {
        title: "Administration Settings",
        description: "Open the administration settings area.",
        path: "/admin/settings",
        Icon: Settings,
        tone: "admin-action-slate"
    }
];

const AdminDashboard = () => {
    const { logout, role, email } = useAuth();
    const navigate = useNavigate();

    const [transactionCount, setTransactionCount] = useState("--");
    const [transactionLoading, setTransactionLoading] = useState(true);

    const [customerCount, setCustomerCount] = useState("--");
    const [customerLoading, setCustomerLoading] = useState(true);

    const [accountCount, setAccountCount] = useState("--");
    const [accountLoading, setAccountLoading] = useState(true);

    const [fraudAlertCount, setFraudAlertCount] = useState("--");
    const [fraudAlertLoading, setFraudAlertLoading] = useState(true);

    const [lastUpdated, setLastUpdated] = useState(null);

    const displayName = email
        ? email.split("@")[0].replace(/[._-]/g, " ")
        : "Administrator";

    const formattedName = displayName.replace(/\b\w/g, (char) =>
        char.toUpperCase()
    );

    const normalizedRole = String(role || "")
        .replace(/^ROLE_/, "")
        .toUpperCase();

    const fetchDashboardData = async () => {
        setTransactionLoading(true);
        setCustomerLoading(true);
        setAccountLoading(true);
        setFraudAlertLoading(true);

        const results = await Promise.allSettled([
            dashboardService.getTransactionCount(),
            customerService.getCustomerCount(),
            accountService.getAccountCount(),
            dashboardService.getFraudAlertCount()
        ]);

        const [transactions, customers, accounts, fraudAlerts] = results;

        if (transactions.status === "fulfilled") {
            setTransactionCount(transactions.value);
        } else {
            console.error("Dashboard data loading failed:", transactions.reason);
            setTransactionCount("--");
        }

        if (customers.status === "fulfilled") {
            setCustomerCount(customers.value);
        } else {
            console.error("Customer count loading failed:", customers.reason);
            setCustomerCount("--");
        }

        if (accounts.status === "fulfilled") {
            setAccountCount(accounts.value);
        } else {
            console.error("Account count loading failed:", accounts.reason);
            setAccountCount("--");
        }

        if (fraudAlerts.status === "fulfilled") {
            setFraudAlertCount(fraudAlerts.value);
        } else {
            console.error("Fraud alert count loading failed:", fraudAlerts.reason);
            setFraudAlertCount("--");
        }

        setTransactionLoading(false);
        setCustomerLoading(false);
        setAccountLoading(false);
        setFraudAlertLoading(false);
        setLastUpdated(new Date());
    };

    useEffect(() => {
        fetchDashboardData();
    }, []);

    const handleLogout = () => {
        logout();
        navigate("/login", { replace: true });
    };

    const metrics = [
        {
            title: "Total Customers",
            value: customerLoading ? "Loading..." : customerCount,
            description: "Registered customers",
            Icon: Users,
            tone: "admin-metric-blue",
            path: "/admin/customers"
        },
        {
            title: "Total Accounts",
            value: accountLoading ? "Loading..." : accountCount,
            description: "Bank accounts in the system",
            Icon: Landmark,
            tone: "admin-metric-purple",
            path: "/admin/accounts"
        },
        {
            title: "Total Transactions",
            value: transactionLoading ? "Loading..." : transactionCount,
            description: "Processed transactions",
            Icon: ArrowLeftRight,
            tone: "admin-metric-green",
            path: "/admin/transactions"
        },
        {
            title: "Fraud Alerts",
            value: fraudAlertLoading ? "Loading..." : fraudAlertCount,
            description: "REVIEW and BLOCK decisions",
            Icon: ShieldAlert,
            tone: "admin-metric-orange",
            path: "/admin/fraud"
        }
    ];

    return (
        <BankFlowLayout
            navItems={ADMIN_NAV_ITEMS}
            activePage="Dashboard"
            onLogout={handleLogout}
        >
            <div className="admin-dashboard">
                <section className="admin-welcome">
                    <div>
                        <span className="admin-eyebrow">BANKFLOW ADMINISTRATION</span>
                        <h1>Welcome back, {formattedName} <span aria-hidden="true">👋</span></h1>
                        <p>Here’s your administration overview and system activity at a glance.</p>
                    </div>

                    <div className="admin-secure-status">
                        <ShieldCheck size={18} />
                        <span>Admin Portal</span>
                    </div>
                </section>

                <section className="admin-section">
                    <div className="admin-section-heading">
                        <div>
                            <h2>System Overview</h2>
                            <p>Key figures across the BankFlow platform</p>
                        </div>

                        <button
                            type="button"
                            className="admin-refresh-button"
                            onClick={fetchDashboardData}
                            disabled={
                                transactionLoading ||
                                customerLoading ||
                                accountLoading ||
                                fraudAlertLoading
                            }
                        >
                            <RefreshCw
                                size={16}
                                className={
                                    transactionLoading ||
                                    customerLoading ||
                                    accountLoading ||
                                    fraudAlertLoading
                                        ? "admin-refresh-spinning"
                                        : ""
                                }
                            />
                            Refresh
                        </button>
                    </div>

                    <div className="admin-metrics-grid">
                        {metrics.map(({ title, value, description, Icon, tone, path }) => (
                            <button
                                type="button"
                                className="admin-metric-card"
                                key={title}
                                onClick={() => navigate(path)}
                            >
                                <span className={`admin-metric-icon ${tone}`}>
                                    <Icon size={23} />
                                </span>
                                <span className="admin-metric-copy">
                                    <span className="admin-metric-title">{title}</span>
                                    <strong>{value}</strong>
                                    <span className="admin-metric-description">{description}</span>
                                </span>
                                <ArrowUpRight className="admin-metric-arrow" size={18} />
                            </button>
                        ))}
                    </div>

                    <div className="admin-updated-row">
                        <span>
                            Signed in as <strong>{normalizedRole || "ADMIN"}</strong>
                        </span>
                        <span>
                            {lastUpdated
                                ? `Last updated ${lastUpdated.toLocaleTimeString("en-IN", {
                                    hour: "2-digit",
                                    minute: "2-digit"
                                })}`
                                : "Loading dashboard data"}
                        </span>
                    </div>
                </section>

                <section className="admin-section admin-quick-section">
                    <div className="admin-section-heading">
                        <div>
                            <h2>Administration</h2>
                            <p>Quick access to existing admin areas</p>
                        </div>
                    </div>

                    <div className="admin-quick-grid">
                        {ADMIN_QUICK_LINKS.map(({ title, description, path, Icon, tone }) => (
                            <button
                                type="button"
                                className="admin-quick-card"
                                key={title}
                                onClick={() => navigate(path)}
                            >
                                <span className={`admin-quick-icon ${tone}`}>
                                    <Icon size={21} />
                                </span>
                                <span className="admin-quick-copy">
                                    <strong>{title}</strong>
                                    <span>{description}</span>
                                </span>
                                <ArrowUpRight size={17} className="admin-quick-arrow" />
                            </button>
                        ))}
                    </div>
                </section>
            </div>
        </BankFlowLayout>
    );
};

export default AdminDashboard;
