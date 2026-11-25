
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import apiClient from "../services/apiClient";
import { API_ENDPOINTS } from "../utils/constants";
import "./Auth.css";

const Register = () => {
    const navigate = useNavigate();

    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [confirmPassword, setConfirmPassword] = useState("");
    const [showPassword, setShowPassword] = useState(false);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");

    const handleRegister = async (event) => {
        event.preventDefault();

        setError("");
        setSuccess("");

        if (password.length < 12 || password.length > 72) {
            setError("Password must contain between 12 and 72 characters.");
            return;
        }

        if (password !== confirmPassword) {
            setError("Passwords do not match.");
            return;
        }

        try {
            setLoading(true);

            const response = await apiClient.post(
                API_ENDPOINTS.AUTH.REGISTER,
                {
                    email: email.trim(),
                    password
                }
            );

            setSuccess(
                response.data?.message ||
                "Registration successful! Please sign in."
            );

            setTimeout(() => navigate("/login"), 1500);
        } catch (err) {
            setError(
                err.response?.data?.message ||
                "Unable to create your account. Please try again."
            );
        } finally {
            setLoading(false);
        }
    };

    return (
        <main className="auth-page">
            <div className="auth-shell">

                <section className="auth-brand-panel">
                    <div className="auth-brand">
                        <div className="auth-logo">B</div>
                        <span>BankFlow</span>
                    </div>

                    <div className="auth-brand-content">
                        <span className="auth-eyebrow">
                            YOUR FINANCIAL JOURNEY STARTS HERE
                        </span>

                        <h1>Banking made simpler. Life made easier.</h1>

                        <p>
                            Create your BankFlow account and experience
                            secure, seamless and smarter banking.
                        </p>
                    </div>

                    <div className="auth-brand-footer">
                        <span>Secure banking experience</span>
                        <span>© 2026 BankFlow</span>
                    </div>
                </section>

                <section className="auth-form-panel">
                    <div className="auth-form-container">

                        <div className="auth-mobile-brand">
                            <div className="auth-logo">B</div>
                            <span>BankFlow</span>
                        </div>

                        <span className="auth-form-eyebrow">
                            GET STARTED
                        </span>

                        <h2>Create your account</h2>

                        <p className="auth-subtitle">
                            Enter your details to join BankFlow.
                        </p>

                        <form onSubmit={handleRegister}>

                            <div className="auth-field">
                                <label htmlFor="register-email">
                                    Email address
                                </label>

                                <input
                                    id="register-email"
                                    type="email"
                                    placeholder="you@example.com"
                                    value={email}
                                    onChange={(e) => setEmail(e.target.value)}
                                    maxLength={254}
                                    autoComplete="email"
                                    required
                                />
                            </div>

                            <div className="auth-field">
                                <label htmlFor="register-password">
                                    Password
                                </label>

                                <div className="auth-input-wrap">
                                    <input
                                        id="register-password"
                                        type={showPassword ? "text" : "password"}
                                        placeholder="At least 12 characters"
                                        value={password}
                                        onChange={(e) => setPassword(e.target.value)}
                                        minLength={12}
                                        maxLength={72}
                                        autoComplete="new-password"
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

                            <div className="auth-field">
                                <label htmlFor="confirm-password">
                                    Confirm password
                                </label>

                                <input
                                    id="confirm-password"
                                    type={showPassword ? "text" : "password"}
                                    placeholder="Re-enter your password"
                                    value={confirmPassword}
                                    onChange={(e) =>
                                        setConfirmPassword(e.target.value)
                                    }
                                    maxLength={72}
                                    autoComplete="new-password"
                                    required
                                />
                            </div>

                            {error && (
                                <div className="auth-error" role="alert">
                                    {error}
                                </div>
                            )}

                            {success && (
                                <div className="auth-success" role="status">
                                    {success}
                                </div>
                            )}

                            <button
                                type="submit"
                                className="auth-submit"
                                disabled={loading}
                            >
                                {loading
                                    ? "Creating account..."
                                    : "Create account"}
                            </button>

                        </form>

                        <p className="auth-switch">
                            Already have an account?{" "}
                            <Link to="/login">Sign in</Link>
                        </p>

                        <p className="auth-security-note">
                            Your security is our priority.
                        </p>

                    </div>
                </section>
            </div>
        </main>
    );
};

export default Register;
