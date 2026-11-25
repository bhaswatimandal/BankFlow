
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import apiClient from "../services/apiClient";
import { API_ENDPOINTS } from "../utils/constants";
import "./Auth.css";

const Login = () => {
    const navigate = useNavigate();
    const { login } = useAuth();

    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [showPassword, setShowPassword] = useState(false);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");

    const handleLogin = async (event) => {
        event.preventDefault();
        setError("");

        try {
            setLoading(true);

            const response = await apiClient.post(
                API_ENDPOINTS.AUTH.LOGIN,
                {
                    email: email.trim(),
                    password
                }
            );

            login(response.data, email);

            const role = JSON.parse(
                atob(
                    response.data.accessToken
                        .split(".")[1]
                        .replace(/-/g, "+")
                        .replace(/_/g, "/")
                        .padEnd(
                            Math.ceil(
                                response.data.accessToken.split(".")[1].length / 4
                            ) * 4,
                            "="
                        )
                )
            ).role;

            switch (role) {
                case "ADMIN":
                    navigate("/admin-dashboard");
                    break;

                case "CUSTOMER":
                    navigate("/customer-dashboard");
                    break;

                case "OPERATOR":
                    navigate("/operator-dashboard");
                    break;

                default:
                    setError("Your account role is not supported.");
                    break;
            }

        } catch (err) {
            console.error("Login failed:", err);

            setError(
                err.response?.data?.message ||
                err.message ||
                "Unable to sign in. Please check your credentials."
            );
        } finally {
            setLoading(false);
        }
    };

    return (
        <main className="auth-page">
            <div className="auth-shell">

                {/* LEFT BRANDING PANEL */}

                <section className="auth-brand-panel">

                    <div className="auth-brand">
                        <div className="auth-logo">B</div>
                        <span>BankFlow</span>
                    </div>

                    <div className="auth-brand-content">

                        <span className="auth-eyebrow">
                            BANKING, MADE SIMPLER
                        </span>

                        <h1>
                            Your money.
                            <br />
                            Your control.
                            <br />
                            Your future.
                        </h1>

                        <p>
                            A smarter way to manage your banking.
                            Access your accounts, track transactions
                            and stay in control from one secure place.
                        </p>

                    </div>

                    <div className="auth-brand-footer">
                        <span>
                            ✓ Secure digital banking experience
                        </span>

                        <span>
                            © 2026 BankFlow Digital Banking Platform
                        </span>
                    </div>

                </section>

                {/* RIGHT LOGIN PANEL */}

                <section className="auth-form-panel">

                    <div className="auth-form-container">

                        <div className="auth-mobile-brand">
                            <div className="auth-logo">B</div>
                            <span>BankFlow</span>
                        </div>

                        <span className="auth-form-eyebrow">
                            WELCOME BACK
                        </span>

                        <h2>Sign in to your account</h2>

                        <p className="auth-subtitle">
                            Enter your credentials to access your
                            banking dashboard.
                        </p>

                        <form onSubmit={handleLogin}>

                            {/* EMAIL */}

                            <div className="auth-field">

                                <label htmlFor="login-email">
                                    Email address
                                </label>

                                <input
                                    id="login-email"
                                    type="email"
                                    placeholder="you@example.com"
                                    value={email}
                                    onChange={(event) =>
                                        setEmail(event.target.value)
                                    }
                                    maxLength={254}
                                    autoComplete="email"
                                    required
                                />

                            </div>

                            {/* PASSWORD */}

                            <div className="auth-field">

                                <label htmlFor="login-password">
                                    Password
                                </label>

                                <div className="auth-input-wrap">

                                    <input
                                        id="login-password"
                                        type={
                                            showPassword
                                                ? "text"
                                                : "password"
                                        }
                                        placeholder="Enter your password"
                                        value={password}
                                        onChange={(event) =>
                                            setPassword(event.target.value)
                                        }
                                        maxLength={72}
                                        autoComplete="current-password"
                                        required
                                    />

                                    <button
                                        type="button"
                                        className="auth-password-toggle"
                                        onClick={() =>
                                            setShowPassword(!showPassword)
                                        }
                                    >
                                        {showPassword ? "Hide" : "Show"}
                                    </button>

                                </div>

                            </div>

                            {/* ERROR MESSAGE */}

                            {error && (
                                <div
                                    className="auth-error"
                                    role="alert"
                                >
                                    {error}
                                </div>
                            )}

                            {/* LOGIN BUTTON */}

                            <button
                                type="submit"
                                className="auth-submit"
                                disabled={loading}
                            >
                                {loading
                                    ? "Signing in..."
                                    : "Sign in →"}
                            </button>

                        </form>

                        {/* REGISTRATION LINK */}

                        <p className="auth-switch">
                            Don't have an account?{" "}
                            <Link to="/register">
                                Create one
                            </Link>
                        </p>

                        <p className="auth-security-note">
                            Your banking session is protected by
                            authenticated access.
                        </p>

                    </div>

                </section>

            </div>
        </main>
    );
};

export default Login;
