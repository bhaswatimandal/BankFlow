
import { NavLink } from "react-router-dom";
import {
    LayoutDashboard,
    Users,
    CreditCard,
    ArrowLeftRight,
    ShieldAlert,
    ClipboardList,
    Settings
} from "lucide-react";

const Sidebar = () => {

    const menuItems = [
        { name: "Dashboard", path: "/admin", icon: LayoutDashboard },
        { name: "Customers", path: "/admin/customers", icon: Users },
        { name: "Accounts", path: "/admin/accounts", icon: CreditCard },
        { name: "Transactions", path: "/admin/transactions", icon: ArrowLeftRight },
        { name: "Fraud Monitoring", path: "/admin/fraud", icon: ShieldAlert },
        { name: "Audit Logs", path: "/admin/audit-logs", icon: ClipboardList },
        { name: "Settings", path: "/admin/settings", icon: Settings },
    ];

    return (
        <aside style={{
            width: "250px",
            minHeight: "100vh",
            backgroundColor: "#172554",
            color: "white",
            padding: "20px"
        }}>

            <h2>BankFlow</h2>
            <p>Administration</p>

            <hr />

            <nav>
                {menuItems.map((item) => {
                    const Icon = item.icon;

                    return (
                        <NavLink
                            key={item.name}
                            to={item.path}
                            style={({ isActive }) => ({
                                display: "flex",
                                alignItems: "center",
                                gap: "12px",
                                padding: "12px",
                                marginBottom: "8px",
                                color: "white",
                                textDecoration: "none",
                                borderRadius: "6px",
                                backgroundColor: isActive ? "#2563eb" : "transparent"
                            })}
                        >
                            <Icon size={18} />
                            {item.name}
                        </NavLink>
                    );
                })}
            </nav>

        </aside>
    );
};

export default Sidebar;
