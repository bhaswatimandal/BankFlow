import apiClient from "./apiClient";
import { API_ENDPOINTS } from "../utils/constants";

const login = async (credentials) => {
    try {
        const response = await apiClient.post(
            API_ENDPOINTS.AUTH.LOGIN,
            credentials
        );

        return response.data;
    } catch (error) {
        throw error;
    }
};

const getCustomerById = async (customerId) => {
    try {
        const response = await apiClient.get(
            API_ENDPOINTS.AUTH.GET_CUSTOMER_BY_ID(customerId)
        );

        return response.data;
    } catch (error) {
        console.error("Failed to fetch customer details:", error);
        throw error;
    }
};

const authService = {
    login,
    getCustomerById,
};

export default authService;