import {
    createContext,
    useContext,
    useEffect,
    useState
} from "react";

import axios from "axios";
import { API_BASE_URL } from "../utils/constants";

const AuthContext = createContext(null);

const getTokenPayload = (token) => {
    try {
        const payload = token.split(".")[1];
        const normalized = payload
            .replace(/-/g, "+")
            .replace(/_/g, "/");

        return JSON.parse(
            atob(
                normalized.padEnd(
                    normalized.length + (4 - normalized.length % 4) % 4,
                    "="
                )
            )
        );
    } catch (error) {
        console.error("Unable to read authentication token:", error);
        return null;
    }
};
// Prevent duplicate refresh requests during React Strict Mode.
let sessionRestorePromise = null;

const restoreSessionRequest = () => {
    if (!sessionRestorePromise) {
        sessionRestorePromise = axios.post(
            `${API_BASE_URL}/api/v1/auth/refresh`,
            {},
            {
                withCredentials: true,
                headers: {
                    "Content-Type": "application/json"
                }
            }
        ).finally(() => {
            sessionRestorePromise = null;
        });
    }

    return sessionRestorePromise;
};
export const AuthProvider = ({ children }) => {

    const [accessToken, setAccessToken] = useState(
        () => localStorage.getItem("accessToken")
    );

    const [customerId, setCustomerId] = useState(
        () => localStorage.getItem("customerId")
    );

    const [role, setRole] = useState(
        () => localStorage.getItem("role")
    );

    const [email, setEmail] = useState(
        () => localStorage.getItem("email")
    );

    const [isAuthReady, setIsAuthReady] = useState(false);

    // Restore the session when the application starts or browser reloads.
    useEffect(() => {
        let isMounted = true;

        const restoreSession = async () => {
            try {
               const response = await restoreSessionRequest();

                const token = response.data?.accessToken;
                const claims = token ? getTokenPayload(token) : null;

                if (!token || !claims?.role) {
                    throw new Error("Invalid refresh response.");
                }

                const authenticatedCustomerId =
                    response.data.customerId ||
                    claims.customerId ||
                    "";

                const authenticatedEmail =
                    localStorage.getItem("email") || "";

                localStorage.setItem("accessToken", token);
                localStorage.setItem("customerId", authenticatedCustomerId);
                localStorage.setItem("role", claims.role);

                if (isMounted) {
                    setAccessToken(token);
                    setCustomerId(authenticatedCustomerId);
                    setRole(claims.role);
                    setEmail(authenticatedEmail);
                }

            } catch (error) {
                console.error("Session restoration failed:", error);

                localStorage.removeItem("accessToken");
                localStorage.removeItem("customerId");
                localStorage.removeItem("role");
                localStorage.removeItem("email");

                if (isMounted) {
                    setAccessToken(null);
                    setCustomerId(null);
                    setRole(null);
                    setEmail(null);
                }

            } finally {
                if (isMounted) {
                    setIsAuthReady(true);
                }
            }
        };

        restoreSession();

        return () => {
            isMounted = false;
        };
    }, []);

    const login = (authResponse, loginEmail) => {
        const token = authResponse.accessToken;
        const claims = getTokenPayload(token);

        if (!token || !claims?.role) {
            throw new Error("Invalid authentication response.");
        }

        const authenticatedCustomerId =
            authResponse.customerId || claims.customerId || "";

        const authenticatedEmail =
            loginEmail?.trim().toLowerCase() || "";

        localStorage.setItem("accessToken", token);
        localStorage.setItem("customerId", authenticatedCustomerId);
        localStorage.setItem("role", claims.role);

        if (authenticatedEmail) {
            localStorage.setItem("email", authenticatedEmail);
        }

        setAccessToken(token);
        setCustomerId(authenticatedCustomerId);
        setRole(claims.role);
        setEmail(authenticatedEmail);
        setIsAuthReady(true);
    };

    // Revoke the backend refresh-token session and clear local authentication.
    const logout = async () => {
        try {
            await axios.post(
                `${API_BASE_URL}/api/v1/auth/logout`,
                {},
                {
                    withCredentials: true,
                    headers: {
                        "Content-Type": "application/json"
                    }
                }
            );

        } catch (error) {
            console.error(
                "Backend logout request failed:",
                error.response?.data || error.message
            );

        } finally {
            localStorage.removeItem("accessToken");
            localStorage.removeItem("customerId");
            localStorage.removeItem("role");
            localStorage.removeItem("email");

            setAccessToken(null);
            setCustomerId(null);
            setRole(null);
            setEmail(null);
            setIsAuthReady(true);
        }
    };

    const isAuthenticated = Boolean(accessToken && role);

    return (
        <AuthContext.Provider
            value={{
                accessToken,
                customerId,
                role,
                email,
                isAuthenticated,
                isAuthReady,
                login,
                logout
            }}
        >
            {children}
        </AuthContext.Provider>
    );
};

export const useAuth = () => useContext(AuthContext);
