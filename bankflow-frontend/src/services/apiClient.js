
import axios from "axios";
import { API_BASE_URL } from "../utils/constants";

const REFRESH_ENDPOINT = "/api/v1/auth/refresh";

const apiClient = axios.create({
    baseURL: API_BASE_URL,
    timeout: 90000,
    withCredentials: true,
    headers: {
        "Content-Type": "application/json",
    },
});

// Separate Axios instance for refresh.
// This prevents the refresh request from triggering its own interceptor.
let isRefreshing = false;
let failedQueue = [];

const processQueue = (error, token = null) => {
    failedQueue.forEach((promise) => {
        if (error) {
            promise.reject(error);
        } else {
            promise.resolve(token);
        }
    });

    failedQueue = [];
};

// Attach the current access token to every API request.
apiClient.interceptors.request.use(
    (config) => {
        const token = localStorage.getItem("accessToken");

        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }

        return config;
    },
    (error) => Promise.reject(error)
);

// Refresh expired access tokens and retry failed requests.
apiClient.interceptors.response.use(
    (response) => response,

    async (error) => {
        const originalRequest = error.config;

        if (
            error.response?.status !== 401 ||
            !originalRequest ||
            originalRequest._retry ||
            originalRequest.url?.includes(REFRESH_ENDPOINT) ||
            originalRequest.url?.includes("/api/v1/auth/login") ||
            originalRequest.url?.includes("/api/v1/auth/register")
        ) {
            return Promise.reject(error);
        }

        originalRequest._retry = true;

        // Queue concurrent requests while one refresh is in progress.
        if (isRefreshing) {
            return new Promise((resolve, reject) => {
                failedQueue.push({ resolve, reject });
            }).then((newToken) => {
                originalRequest.headers =
                    originalRequest.headers || {};

                originalRequest.headers.Authorization =
                    `Bearer ${newToken}`;

                return apiClient(originalRequest);
            });
        }

        isRefreshing = true;

        try {
            const refreshResponse = await axios.post(
                `${API_BASE_URL}${REFRESH_ENDPOINT}`,
                {},
                {
                    withCredentials: true,
                    headers: {
                        "Content-Type": "application/json",
                    },
                }
            );

            const newAccessToken =
                refreshResponse.data?.accessToken;

            if (!newAccessToken) {
                throw new Error(
                    "Refresh response did not contain an access token."
                );
            }

            localStorage.setItem("accessToken", newAccessToken);

            // Release all queued requests with the new token.
            processQueue(null, newAccessToken);

            originalRequest.headers =
                originalRequest.headers || {};

            originalRequest.headers.Authorization =
                `Bearer ${newAccessToken}`;

            return apiClient(originalRequest);

        } catch (refreshError) {
            processQueue(refreshError, null);

            return Promise.reject(refreshError);

        } finally {
            isRefreshing = false;
        }
    }
);

export default apiClient;
