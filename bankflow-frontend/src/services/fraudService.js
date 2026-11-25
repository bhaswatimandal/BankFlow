
import apiClient from "./apiClient";
import { API_ENDPOINTS } from "../utils/constants";

const getFraudAlerts = async ({
    page = 0,
    size = 10,
    decision
} = {}) => {
    try {
        const params = { page, size };

        if (decision) {
            params.decision = decision;
        }

        const response = await apiClient.get(
            API_ENDPOINTS.FRAUD.GET_ALERTS,
            { params }
        );

        return response.data;
    } catch (error) {
        console.error("Failed to fetch fraud alerts:", error);
        throw error;
    }
};

const fraudService = {
    getFraudAlerts
};

export default fraudService;
