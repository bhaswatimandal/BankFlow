
import apiClient from "./apiClient";
import { API_ENDPOINTS } from "../utils/constants";

const getTransactionCount = async () => {
    try {
        const response = await apiClient.get(
            API_ENDPOINTS.TRANSACTIONS.GET_ALL,
            {
                params: {
                    page: 0,
                    size: 1,
                },
            }
        );

        return response.data.totalElements;

    } catch (error) {
        console.error("Failed to fetch transaction count:", error);
        throw error;
    }
};

const getFraudAlertCount = async () => {
    try {
        const response = await apiClient.get(
            API_ENDPOINTS.FRAUD.GET_ALERTS,
            {
                params: {
                    page: 0,
                    size: 1,
                },
            }
        );

        return response.data.totalElements;

    } catch (error) {
        console.error("Failed to fetch fraud alert count:", error);
        throw error;
    }
};

const dashboardService = {
    getTransactionCount,
    getFraudAlertCount,
};

export default dashboardService;
