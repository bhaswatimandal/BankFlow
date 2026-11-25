import { useEffect, useState } from "react";

import { NavLink, useNavigate, useLocation } from "react-router-dom";

import { useAuth } from "../context/AuthContext";

import notificationService from "../services/notificationService";

import "./BankFlowLayout.css";

import {

    Menu,

    ArrowLeft,

    Landmark,

    Search,
	
	Users,

    Bell,

    ChevronDown,

    LayoutDashboard,

    Wallet,

    CreditCard,

    History,

    ShieldAlert,

    ArrowLeftRight,

    Send,

    ShieldCheck,

    ClipboardList,

    Settings,

    Headset,

    LogOut,

    UserRound,

    Bot,

    X,

    RefreshCw,

    CheckCircle2,

    BellRing

} from "lucide-react";


const iconMap = {
    Dashboard: LayoutDashboard,
    Customers: Users,
    Accounts: CreditCard,
    Transactions: ArrowLeftRight,
    "Fund Transfer": Send,
    "Fraud & Security": ShieldCheck,
    "Fraud Monitoring": ShieldAlert,
    "Requests & Issues": ClipboardList,
    "AI Assistant": Bot,
    "Audit Logs": History,
    Settings: Settings
};


const CUSTOMER_NAV_ITEMS = [

    { label: "Dashboard", path: "/customer" },

    { label: "Accounts", path: "/accounts" },

    { label: "Transactions", path: "/transactions" },

    { label: "Fund Transfer", path: "/transfer" },

    { label: "Requests & Issues", path: "/customer/issues", searchTerms: "support help complaints requests" },

    { label: "AI Assistant", path: "/customer/ai-assistant", searchTerms: "assistant chatbot help" },

    { label: "Fraud Alerts", path: "/fraud-alerts", searchTerms: "security fraud alerts" },

    { label: "Settings", path: "/customer/settings", searchTerms: "profile preferences settings" }

];

const getNotificationTitle = (notification) => {

    const type = String(notification?.notificationType || "").toUpperCase();

    if (type.includes("DEBIT")) return "Transaction Debited";

    if (type.includes("CREDIT")) return "Transaction Credited";

    if (type.includes("ISSUE")) return "Customer Issue Update";

    if (type.includes("FRAUD")) return "Security Alert";

    const transactionType = notification?.transactionType;

    return transactionType

        ? `${String(transactionType).replaceAll("_", " ")} Update`

        : "Account Activity";

};

const formatNotificationAmount = (notification) => {

    if (notification?.amount === null || notification?.amount === undefined) {

        return "";

    }

    const currency = notification.currency || "INR";

    const amount = Number(notification.amount);

    const formattedAmount = Number.isFinite(amount)

        ? new Intl.NumberFormat("en-IN", {

              minimumFractionDigits: 2,

              maximumFractionDigits: 2

          }).format(amount)

        : notification.amount;

    return `${currency} ${formattedAmount}`;

};

const formatNotificationDate = (notification) => {

    const value = notification?.createdAt || notification?.eventTimestamp;

    if (!value) return "";

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) return "";

    return date.toLocaleString("en-IN", {

        day: "2-digit",

        month: "short",

        year: "numeric",

        hour: "2-digit",

        minute: "2-digit"

    });

};

const BankFlowLayout = ({

    children,

    navItems = [],

    activePage = "Dashboard",

    onLogout

}) => {

    const { email, role, customerId } = useAuth();

    const navigate = useNavigate();

    const location = useLocation();

    const normalizedRole = String(role || "")

        .replace(/^ROLE_/, "")

        .toUpperCase();

    const effectiveNavItems =

        normalizedRole === "CUSTOMER" ? CUSTOMER_NAV_ITEMS : navItems;

    const dashboardPath = {

        CUSTOMER: "/customer",

        ADMIN: "/admin",

        OPERATOR: "/operator"

    }[normalizedRole] || "/customer";

    const supportPath = {

        CUSTOMER: "/customer/issues",

        ADMIN: "/admin/customer-support",

        OPERATOR: "/operator/customer-support"

    }[normalizedRole] || "/customer/issues";

    const showDashboardBackButton = location.pathname !== dashboardPath;

    const userName = email || "BankFlow User";

    const displayName = email ? email.split("@")[0] : "BankFlow User";

    const [collapsed, setCollapsed] = useState(false);

    const [profileOpen, setProfileOpen] = useState(false);

    const [notificationOpen, setNotificationOpen] = useState(false);

    const [searchText, setSearchText] = useState("");

    const [searchOpen, setSearchOpen] = useState(false);

    const [activeSearchIndex, setActiveSearchIndex] = useState(0);

    const [notifications, setNotifications] = useState([]);

    const [unreadCount, setUnreadCount] = useState(0);

    const [notificationLoading, setNotificationLoading] = useState(false);

    const [notificationError, setNotificationError] = useState("");

    const [markingNotificationId, setMarkingNotificationId] = useState(null);

    const initials = displayName

        .split(/[._\s-]+/)

        .filter(Boolean)

        .slice(0, 2)

        .map((part) => part[0].toUpperCase())

        .join("");

    const searchableItems = effectiveNavItems.map((item) => ({

        ...item,

        searchText: `${item.label} ${item.searchTerms || ""}`.toLowerCase()

    }));

    const filteredSearchItems = searchText.trim()

        ? searchableItems.filter((item) =>

              item.searchText.includes(searchText.trim().toLowerCase())

          ).slice(0, 6)

        : [];

    const handleSearchSelect = (item) => {

        if (!item?.path) return;

        navigate(item.path);

        setSearchText("");

        setSearchOpen(false);

        setActiveSearchIndex(0);

    };

    const handleSearchKeyDown = (event) => {

        if (event.key === "Escape") {

            setSearchOpen(false);

            return;

        }

        if (!searchOpen || filteredSearchItems.length === 0) {

            if (event.key === "Enter" && filteredSearchItems.length === 0) {

                event.preventDefault();

            }

            return;

        }

        if (event.key === "ArrowDown") {

            event.preventDefault();

            setActiveSearchIndex((current) =>

                Math.min(current + 1, filteredSearchItems.length - 1)

            );

        } else if (event.key === "ArrowUp") {

            event.preventDefault();

            setActiveSearchIndex((current) => Math.max(current - 1, 0));

        } else if (event.key === "Enter") {

            event.preventDefault();

            handleSearchSelect(filteredSearchItems[activeSearchIndex] || filteredSearchItems[0]);

        }

    };

    useEffect(() => {

        const handleShortcut = (event) => {

            if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "k") {

                event.preventDefault();

                document.getElementById("bf-global-search")?.focus();

                setSearchOpen(true);

            }

        };

        window.addEventListener("keydown", handleShortcut);

        return () => window.removeEventListener("keydown", handleShortcut);

    }, []);

    const fetchUnreadCount = async () => {

        if (!customerId) return;

        try {

            const response = await notificationService.getUnreadNotifications(

                customerId,

                0,

                1

            );

            const page = response?.data ?? response;

            setUnreadCount(Number(page?.totalElements ?? 0));

        } catch (error) {

            console.error("Failed to load unread notification count:", error);

        }

    };

    const fetchNotifications = async () => {

        if (!customerId) return;

        setNotificationLoading(true);

        setNotificationError("");

        try {

            const response = await notificationService.getNotifications(

                customerId,

                0,

                8

            );

            const page = response?.data ?? response;

            setNotifications(Array.isArray(page?.content) ? page.content : []);

        } catch (error) {

            console.error("Failed to load notifications:", error);

            setNotificationError("We couldn't load your notifications. Please try again.");

        } finally {

            setNotificationLoading(false);

        }

    };

    useEffect(() => {

        if (customerId) fetchUnreadCount();

    }, [customerId]);

    const handleNotificationToggle = async () => {

        const shouldOpen = !notificationOpen;

        setNotificationOpen(shouldOpen);

        setProfileOpen(false);

        if (shouldOpen) {

            await Promise.all([fetchNotifications(), fetchUnreadCount()]);

        }

    };

    const handleMarkAsRead = async (notification) => {

        if (!customerId || !notification?.notificationId) return;

        setMarkingNotificationId(notification.notificationId);

        try {

            await notificationService.markAsRead(

                customerId,

                notification.notificationId

            );

            setNotifications((current) =>

                current.map((item) =>

                    item.notificationId === notification.notificationId

                        ? { ...item, notificationStatus: "READ" }

                        : item

                )

            );

            setUnreadCount((current) => Math.max(0, current - 1));

        } catch (error) {

            console.error("Failed to mark notification as read:", error);

            setNotificationError("Unable to update this notification. Please try again.");

        } finally {

            setMarkingNotificationId(null);

        }

    };

    const isUnread = (notification) =>

        String(notification?.notificationStatus || "").toUpperCase() === "UNREAD";

    const handleNotificationClick = async (notification) => {

        if (!notification?.transactionId) return;

        const notificationType = String(notification?.notificationType || "").toUpperCase();

        const isFraudNotification = notificationType.includes("FRAUD") || notificationType.includes("SECURITY");

        setNotificationOpen(false);

        if (isUnread(notification)) {

            await handleMarkAsRead(notification);

        }

        if (isFraudNotification) {

            navigate("/fraud-alerts", {

                state: { openFraudTransactionId: notification.transactionId }

            });

            return;

        }

        navigate("/transactions", {

            state: { openTransactionId: notification.transactionId }

        });

    };

    return (

        <div className={`bf-layout ${collapsed ? "bf-sidebar-collapsed" : ""}`}>

            <aside className="bf-sidebar">

                <div className="bf-brand">

                    <div className="bf-brand-logo" aria-label="BankFlow logo">

                        <Landmark size={25} strokeWidth={2.15} />

                        <span className="bf-brand-flow-mark">

                            <ArrowLeftRight size={12} strokeWidth={2.8} />

                        </span>

                    </div>

                    {!collapsed && (

                        <div className="bf-brand-text">

                            <strong>BankFlow</strong>

                            <span>Digital Banking Platform</span>

                        </div>

                    )}

                </div>

                <div className="bf-sidebar-caption">

                    {!collapsed && "MAIN MENU"}

                </div>

                <nav className="bf-navigation">

                    {effectiveNavItems.map((item) => {

                        const Icon = iconMap[item.label] || LayoutDashboard;

                        return (

                            <NavLink

                                key={item.label}

                                to={item.path}

                                end={item.path === "/customer" || item.path === "/admin" || item.path === "/operator"}

                                title={collapsed ? item.label : undefined}

                                className={({ isActive }) =>

                                    `bf-nav-item ${isActive || activePage === item.label ? "active" : ""}`

                                }

                            >

                                <Icon size={19} strokeWidth={2} />

                                {!collapsed && <span>{item.label}</span>}

                                {!collapsed && item.expandable && (

                                    <ChevronDown className="bf-nav-chevron" size={15} />

                                )}

                            </NavLink>

                        );

                    })}

                </nav>

                <div className="bf-sidebar-bottom">

    				<button

    				    type="button"

    				    className={`bf-support-button ${

    				        location.pathname === supportPath ? "active" : ""

    				    }`}

    				    title="Customer Support"

    				    onClick={() => navigate(supportPath)}

    				>

    				    <Headset size={20} />

    				    {!collapsed && <span>Customer Support</span>}

    				</button>

                    {!collapsed && (

                        <div className="bf-sidebar-footer">

                            <span>Secure Digital Banking</span>

                            <span>© 2026 BankFlow</span>

                        </div>

                    )}

                </div>

            </aside>

            <div className="bf-main-area">

                <header className="bf-topbar">

                    <button

                        type="button"

                        className="bf-icon-button bf-menu-button"

                        onClick={() => setCollapsed(!collapsed)}

                        aria-label="Toggle sidebar"

                    >

                        {collapsed ? <Menu size={22} /> : <X size={21} />}

                    </button>

                    {showDashboardBackButton && (

                        <button

                            type="button"

                            className="bf-back-dashboard-button"

                            onClick={() => navigate(dashboardPath)}

                            title="Back to Dashboard"

                            aria-label="Back to Dashboard"

                        >

                            <ArrowLeft size={19} />

                        </button>

                    )}

                    <div className={`bf-search-wrapper ${searchOpen && filteredSearchItems.length ? "is-open" : ""}`}>

                        <div className="bf-search">

                            <Search size={19} />

                            <input

                                id="bf-global-search"

                                type="search"

                                placeholder="Search transactions, accounts, services..."

                                value={searchText}

                                autoComplete="off"

                                aria-label="Search BankFlow pages"

                                aria-expanded={searchOpen && filteredSearchItems.length > 0}

                                aria-controls="bf-search-results"

                                onFocus={() => setSearchOpen(true)}

                                onChange={(event) => {

                                    setSearchText(event.target.value);

                                    setActiveSearchIndex(0);

                                    setSearchOpen(true);

                                }}

                                onKeyDown={handleSearchKeyDown}

                            />

                            {searchText && (

                                <button

                                    type="button"

                                    className="bf-search-clear"

                                    onClick={() => { setSearchText(""); setSearchOpen(false); }}

                                    aria-label="Clear search"

                                >

                                    <X size={15} />

                                </button>

                            )}

                        </div>

                        {searchOpen && searchText.trim() && (

                            <div className="bf-search-results" id="bf-search-results" role="listbox">

                                {filteredSearchItems.length > 0 ? (

                                    filteredSearchItems.map((item, index) => {

                                        const Icon = iconMap[item.label] || Search;

                                        return (

                                            <button

                                                type="button"

                                                role="option"

                                                aria-selected={index === activeSearchIndex}

                                                className={`bf-search-result ${index === activeSearchIndex ? "is-active" : ""}`}

                                                key={`${item.label}-${item.path}`}

                                                onMouseEnter={() => setActiveSearchIndex(index)}

                                                onClick={() => handleSearchSelect(item)}

                                            >

                                                <span className="bf-search-result-icon"><Icon size={17} /></span>

                                                <span className="bf-search-result-copy">

                                                    <strong>{item.label}</strong>

                                                    <small>Open {item.label}</small>

                                                </span>

                                                <ArrowLeftRight size={15} className="bf-search-result-arrow" />

                                            </button>

                                        );

                                    })

                                ) : (

                                    <div className="bf-search-no-results">

                                        <Search size={17} />

                                        <span>No matching BankFlow pages found</span>

                                    </div>

                                )}

                            </div>

                        )}

                    </div>

                    <div className="bf-topbar-actions">

                        <div className="bf-notification-wrapper">

                            <button

                                type="button"

                                className="bf-icon-button bf-notification-button"

                                onClick={handleNotificationToggle}

                                aria-label="Notifications"

                                aria-expanded={notificationOpen}

                                title="Notifications"

                            >

                                <Bell size={20} />

                                {unreadCount > 0 && (

                                    <span className="bf-notification-count">

                                        {unreadCount > 99 ? "99+" : unreadCount}

                                    </span>

                                )}

                            </button>

                            {notificationOpen && (

                                <section className="bf-notification-dropdown" aria-label="Notifications">

                                    <div className="bf-notification-header">

                                        <div className="bf-notification-heading">

                                            <span className="bf-notification-heading-icon">

                                                <BellRing size={19} />

                                            </span>

                                            <div>

                                                <h3>Notifications</h3>

                                                <p>Your latest account updates</p>

                                            </div>

                                        </div>

                                        <div className="bf-notification-header-actions">

                                            <span className="bf-unread-pill">

                                                {unreadCount} unread

                                            </span>

                                            <button

                                                type="button"

                                                className="bf-notification-refresh"

                                                onClick={() => Promise.all([fetchNotifications(), fetchUnreadCount()])}

                                                aria-label="Refresh notifications"

                                                title="Refresh"

                                            >

                                                <RefreshCw size={16} />

                                            </button>

                                        </div>

                                    </div>

                                    <div className="bf-notification-list">

                                        {notificationLoading ? (

                                            <div className="bf-notification-state">

                                                <span className="bf-notification-spinner" />

                                                <span>Loading your updates...</span>

                                            </div>

                                        ) : notificationError ? (

                                            <div className="bf-notification-state bf-notification-error">

                                                <p>{notificationError}</p>

                                                <button type="button" onClick={fetchNotifications}>Try again</button>

                                            </div>

                                        ) : notifications.length === 0 ? (

                                            <div className="bf-notification-state">

                                                <span className="bf-notification-empty-icon"><Bell size={20} /></span>

                                                <strong>You're all caught up</strong>

                                                <p>New account activity will appear here.</p>

                                            </div>

                                        ) : (

                                            notifications.map((notification) => {

                                                const unread = isUnread(notification);

                                                const credited = String(notification?.notificationType || "").toUpperCase().includes("CREDIT");

                                                const Icon = credited ? CheckCircle2 : ArrowLeftRight;

                                                const amount = formatNotificationAmount(notification);

                                                const timestamp = formatNotificationDate(notification);

                                                return (

                                                    <article

                                                        className={`bf-notification-item ${unread ? "is-unread" : "is-read"} ${notification.transactionId ? "is-clickable" : ""}`}

                                                        key={notification.notificationId}

                                                        role={notification.transactionId ? "button" : undefined}

                                                        tabIndex={notification.transactionId ? 0 : undefined}

                                                        onClick={() => handleNotificationClick(notification)}

                                                        onKeyDown={(event) => {

                                                            if (notification.transactionId && (event.key === "Enter" || event.key === " ")) {

                                                                event.preventDefault();

                                                                handleNotificationClick(notification);

                                                            }

                                                        }}

                                                        title={notification.transactionId ? "Open transaction details" : undefined}

                                                    >

                                                        <span className={`bf-notification-icon ${credited ? "is-credit" : "is-transaction"}`}>

                                                            <Icon size={19} strokeWidth={2.1} />

                                                        </span>

                                                        <div className="bf-notification-content">

                                                            <div className="bf-notification-title-row">

                                                                <h4>{getNotificationTitle(notification)}</h4>

                                                                {unread && <span className="bf-notification-unread-dot" />}

                                                            </div>

                                                            <p className="bf-notification-description">

                                                                {notification.transactionType || "Account"} transaction

                                                                {amount ? ` · ${amount}` : ""}

                                                            </p>

                                                            {timestamp && <time className="bf-notification-time">{timestamp}</time>}

                                                        </div>

                                                        {unread ? (

                                                            <button

                                                                type="button"

                                                                className="bf-mark-read-button"

                                                                onClick={(event) => {

                                                                    event.stopPropagation();

                                                                    handleMarkAsRead(notification);

                                                                }}

                                                                disabled={markingNotificationId === notification.notificationId}

                                                            >

                                                                {markingNotificationId === notification.notificationId ? "Saving..." : "Mark read"}

                                                            </button>

                                                        ) : (

                                                            <span className="bf-read-label">Read</span>

                                                        )}

                                                    </article>

                                                );

                                            })

                                        )}

                                    </div>

                                    <div className="bf-notification-footer">

                                        <span>BankFlow secure account activity</span>

                                    </div>

                                </section>

                            )}

                        </div>

                        <div className="bf-profile-wrapper">

                            <button

                                type="button"

                                className="bf-profile-button"

                                onClick={() => {

                                    setProfileOpen(!profileOpen);

                                    setNotificationOpen(false);

                                }}

                            >

                                <span className="bf-avatar">{initials || "U"}</span>

                                <span className="bf-profile-details">

                                    <strong>{displayName}</strong>

                                    <small>{role || "CUSTOMER"}</small>

                                </span>

                                <ChevronDown size={17} />

                            </button>

                            {profileOpen && (

                                <div className="bf-profile-menu">

                                    <div className="bf-profile-menu-user">

                                        <UserRound size={17} />

                                        <span>{userName}</span>

                                    </div>

                                    <div className="bf-profile-menu-role">{role}</div>

                                    <button type="button" onClick={onLogout}>

                                        <LogOut size={17} />

                                        Sign out

                                    </button>

                                </div>

                            )}

                        </div>

                    </div>

                </header>

                <main className="bf-content">{children}</main>

            </div>

        </div>

    );

};

export default BankFlowLayout;
