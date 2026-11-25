
import apiClient from "./apiClient";
import { API_ENDPOINTS } from "../utils/constants";

const getCustomerCount = async () => {
    try {
        const response = await apiClient.get(
            API_ENDPOINTS.CUSTOMERS.GET_COUNT
        );

        return response.data;
    } catch (error) {
        console.error("Failed to fetch customer count:", error);
        throw error;
    }
};

const getAllCustomers = async () => {
    try {
        const response = await apiClient.get(
            API_ENDPOINTS.CUSTOMERS.GET_ALL
        );

        return response.data;
    } catch (error) {
        console.error("Failed to fetch all customers:", error);
        throw error;
    }
};

const customerService = {
    getCustomerCount,
    getAllCustomers
};

export default customerService;
