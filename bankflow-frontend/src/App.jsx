import AdminDashboard from "./pages/AdminDashboard";
import CustomerDashboard from "./pages/CustomerDashboard";
import FundTransfer from "./pages/FundTransfer";
import MyAccounts from "./pages/MyAccounts";
import FraudAlerts from "./pages/FraudAlerts";
import CustomerIssues from "./pages/CustomerIssues";
import TransactionHistory from "./pages/TransactionHistory";
import Settings from "./pages/Settings";
import CustomerAIAssistant from "./pages/CustomerAIAssistant";
import CustomerSupportManagement from "./pages/CustomerSupportManagement";
import AdminAccounts from "./pages/AdminAccounts";
import AdminCustomers from "./pages/AdminCustomers";
import AdminFraudMonitoring from "./pages/AdminFraudMonitoring";
import AdminSettings from "./pages/AdminSettings";
import AdminTransactions from "./pages/AdminTransactions";
import AdminAuditLogs from "./pages/AdminAuditLogs";
import {
    BrowserRouter,
    Routes,
    Route,
    Navigate,
    useNavigate
} from "react-router-dom";

import { AuthProvider, useAuth } from "./context/AuthContext";

import Login from "./pages/Login";
import ProtectedRoute from "./routes/ProtectedRoute";
import Register from "./pages/Register";

function Dashboard({ title }) {

    const { logout } = useAuth();
    const navigate = useNavigate();

    const handleLogout = () => {
        logout();
        navigate("/login", { replace: true });
    };

    return (
        <div>
            <h1>BankFlow</h1>
            <h2>{title}</h2>
            <p>Welcome to your BankFlow dashboard!</p>

            <button onClick={handleLogout}>
                Logout
            </button>
        </div>
    );
}

function HomeRedirect() {

    const { isAuthenticated, role } = useAuth();

    const rolePaths = {
        ADMIN: "/admin",
        CUSTOMER: "/customer",
        OPERATOR: "/operator",
    };

    if (!isAuthenticated) {
        return <Navigate to="/login" replace />;
    }

    return (
        <Navigate
            to={rolePaths[role] || "/login"}
            replace
        />
    );
}

function App() {

    return (
        <AuthProvider>
            <BrowserRouter>
                <Routes>

                    <Route path="/login" element={<Login />} />
					<Route path="/register" element={<Register />} />

                    <Route element={<ProtectedRoute allowedRoles={["ADMIN"]} />}>
						<Route
						    path="/admin"
						    element={<AdminDashboard />}
						/>	
						<Route
						    path="/admin/customer-support"
						    element={<CustomerSupportManagement />}
						/>	
						<Route
						    path="/admin/accounts"
						    element={<AdminAccounts />}
						/>	
						<Route
						    path="/admin/customers"
						    element={<AdminCustomers />}
						/>	
						<Route
						    path="/admin/fraud"
						    element={<AdminFraudMonitoring />}
						/>	
						<Route
						    path="/admin/settings"
						    element={<AdminSettings />}
						/>
						<Route
						    path="/admin/transactions"
						    element={<AdminTransactions />}
						/>
						<Route
						    path="/admin/audit-logs"
						    element={<AdminAuditLogs />}
						/>																																																																										
					</Route>
					<Route element={<ProtectedRoute allowedRoles={["CUSTOMER"]} />}>
					    <Route path="/customer" element={<CustomerDashboard />} />
					    <Route path="/transfer" element={<FundTransfer />} />
						<Route
						    path="/transactions"
						    element={<TransactionHistory />}
						/>
						<Route
						    path="/accounts"
						    element={<MyAccounts />}
						/>
						<Route
						    path="/fraud-alerts"
						    element={<FraudAlerts />}
						/>
						<Route
						    path="/customer/issues"
						    element={<CustomerIssues />}
						/>
						<Route
						    path="/customer/settings"
						    element={<Settings />}
						/>
						<Route
						    path="/customer/ai-assistant"
						    element={<CustomerAIAssistant />}
						/>
					</Route>
		
                    <Route element={<ProtectedRoute allowedRoles={["OPERATOR"]} />}>
                        <Route
                            path="/operator"
                            element={<Dashboard title="Operator Dashboard" />}
                        />
						<Route
						    path="/operator/customer-support"
						    element={<CustomerSupportManagement />}
						/>
                    </Route>

                    <Route path="/" element={<HomeRedirect />} />
                    <Route path="*" element={<HomeRedirect />} />

                </Routes>
            </BrowserRouter>
        </AuthProvider>
    );
}

export default App;
