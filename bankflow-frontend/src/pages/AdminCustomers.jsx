
import { useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
    Users,
    RefreshCw,
    Search,
    UserRound,
    CalendarDays,
    Mail
} from "lucide-react";

import BankFlowLayout from "../components/BankFlowLayout";
import { useAuth } from "../context/AuthContext";
import customerService from "../services/customerService";

import "./AdminCustomers.css";

const AdminCustomers = () => {
    const navigate = useNavigate();
    const { logout } = useAuth();

    const [customers, setCustomers] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [searchTerm, setSearchTerm] = useState("");
    const [statusFilter, setStatusFilter] = useState("ALL");


	const navItems = [
	    { label: "Dashboard", path: "/admin" },
	    { label: "Customers", path: "/admin/customers" },
	    { label: "Accounts", path: "/admin/accounts" },
	    { label: "Transactions", path: "/admin/transactions" },
	    { label: "Fraud & Security", path: "/admin/fraud" },
	    { label: "Audit Logs", path: "/admin/audit-logs" },
	    { label: "Settings", path: "/admin/settings" }
	];


    const handleLogout = () => {
        logout();
        navigate("/login", { replace: true });
    };

    const fetchCustomers = useCallback(async () => {
        try {
            setLoading(true);
            setError("");

            const response = await customerService.getAllCustomers();

            setCustomers(Array.isArray(response) ? response : []);
        } catch (err) {
            console.error("Failed to fetch customers:", err);
            setError("Unable to load customers. Please try again.");
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        fetchCustomers();
    }, [fetchCustomers]);

    const filteredCustomers = useMemo(() => {
        const search = searchTerm.trim().toLowerCase();

        return customers.filter((customer) => {
            const matchesSearch =
                !search ||
                customer.email?.toLowerCase().includes(search) ||
                customer.customerId?.toLowerCase().includes(search);

            const matchesStatus =
                statusFilter === "ALL" ||
                customer.status?.toUpperCase() === statusFilter;

            return matchesSearch && matchesStatus;
        });
    }, [customers, searchTerm, statusFilter]);

    const formatDate = (date) => {
        if (!date) return "Not available";

        const parsedDate = new Date(date);

        if (Number.isNaN(parsedDate.getTime())) {
            return "Not available";
        }

        return parsedDate.toLocaleDateString("en-IN", {
            day: "2-digit",
            month: "short",
            year: "numeric"
        });
    };

    return (
        <BankFlowLayout
            navItems={navItems}
            activePage="Customers"
            onLogout={handleLogout}
        >
            <div className="admin-customers-page">
                <section className="admin-customers-header">
                    <div>
                        <h1>Customer Management</h1>
                        <p>
                            View and monitor customers registered with BankFlow.
                        </p>
                    </div>

                    <button
                        type="button"
                        className="admin-customers-refresh"
                        onClick={fetchCustomers}
                        disabled={loading}
                    >
                        <RefreshCw
                            size={17}
                            className={loading ? "admin-customers-spinning" : ""}
                        />
                        {loading ? "Loading..." : "Refresh"}
                    </button>
                </section>

                <section className="admin-customers-summary">
                    <div className="admin-customers-summary-icon">
                        <Users size={24} />
                    </div>
                    <div>
                        <span>Total Registered Customers</span>
                        <strong>{customers.length}</strong>
                    </div>
                </section>

                <section className="admin-customers-panel">
                    <div className="admin-customers-panel-heading">
                        <div>
                            <h2>Registered Customers</h2>
                            <p>
                                Customer records available in the system
                            </p>
                        </div>
                        <span className="admin-customers-count">
                            {filteredCustomers.length} records
                        </span>
                    </div>

                    <div className="admin-customers-toolbar">
                        <div className="admin-customers-search">
                            <Search size={17} />
                            <input
                                type="text"
                                placeholder="Search by email or customer ID..."
                                value={searchTerm}
                                onChange={(event) =>
                                    setSearchTerm(event.target.value)
                                }
                            />
                        </div>

                        <select
                            value={statusFilter}
                            onChange={(event) =>
                                setStatusFilter(event.target.value)
                            }
                            aria-label="Filter customers by status"
                        >
                            <option value="ALL">All Statuses</option>
                            <option value="ACTIVE">Active</option>
                            <option value="INACTIVE">Inactive</option>
                            <option value="BLOCKED">Blocked</option>
                        </select>
                    </div>

                    {error && (
                        <div className="admin-customers-error">
                            {error}
                            <button type="button" onClick={fetchCustomers}>
                                Retry
                            </button>
                        </div>
                    )}

                    {loading ? (
                        <div className="admin-customers-state">
                            <RefreshCw className="admin-customers-spinning" />
                            <p>Loading customer records...</p>
                        </div>
                    ) : !error && filteredCustomers.length === 0 ? (
                        <div className="admin-customers-state">
                            <UserRound size={34} />
                            <h3>
                                {customers.length === 0
                                    ? "No customers registered yet"
                                    : "No matching customers found"}
                            </h3>
                            <p>
                                {customers.length === 0
                                    ? "Registered customer records will appear here."
                                    : "Try changing your search or status filter."}
                            </p>
                        </div>
                    ) : !error ? (
                        <div className="admin-customers-table-wrapper">
                            <table className="admin-customers-table">
                                <thead>
                                    <tr>
                                        <th>Customer</th>
                                        <th>Customer ID</th>
                                        <th>Status</th>
                                        <th>Registration Date</th>
                                    </tr>
                                </thead>

                                <tbody>
                                    {filteredCustomers.map((customer) => (
                                        <tr key={customer.customerId}>
                                            <td>
                                                <div className="admin-customer-email">
                                                    <span className="admin-customer-avatar">
                                                        <UserRound size={17} />
                                                    </span>
                                                    <span>
                                                        <strong>
                                                            {customer.email || "Email unavailable"}
                                                        </strong>
                                                        <small>
                                                            <Mail size={12} />
                                                            Registered customer
                                                        </small>
                                                    </span>
                                                </div>
                                            </td>

                                            <td className="admin-customer-id">
                                                {customer.customerId || "—"}
                                            </td>

                                            <td>
                                                <span
                                                    className={`admin-customer-status ${
                                                        customer.status?.toLowerCase() || "unknown"
                                                    }`}
                                                >
                                                    {customer.status || "UNKNOWN"}
                                                </span>
                                            </td>

                                            <td>
                                                <span className="admin-customer-date">
                                                    <CalendarDays size={14} />
                                                    {formatDate(customer.createdAt)}
                                                </span>
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    ) : null}
                </section>
            </div>
        </BankFlowLayout>
    );
};

export default AdminCustomers;
