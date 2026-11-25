
import apiClient from "./apiClient";
import { API_ENDPOINTS } from "../utils/constants";

const getRecentTransactions = async (accountIds, limit = 5) => {
    try {
        const params = new URLSearchParams();

        accountIds.forEach((accountId) => {
            params.append("accountIds", accountId);
        });

        params.append("limit", limit);

        const response = await apiClient.get(
            API_ENDPOINTS.TRANSACTIONS.GET_RECENT,
            { params }
        );

        return response.data;

    } catch (error) {
        console.error("Failed to fetch recent transactions:", error);
        throw error;
    }
};

const createTransaction = async (transactionRequest) => {
    try {
        const response = await apiClient.post(
            API_ENDPOINTS.TRANSACTIONS.CREATE,
            transactionRequest
        );

        return response.data;

    } catch (error) {
        console.error("Failed to create transaction:", error);
        throw error;
    }
};


const getAllTransactions = async ({
    page = 0,
    size = 10,
    sortBy = "createdAt",
    sortDirection = "desc",
    status,
    type,
    minAmount,
    maxAmount
} = {}) => {
    try {
        const params = new URLSearchParams();

        params.append("page", page);
        params.append("size", size);

        if (sortBy) params.append("sortBy", sortBy);
        if (sortDirection) params.append("sortDirection", sortDirection);
        if (status) params.append("status", status);
        if (type) params.append("type", type);
        if (minAmount !== undefined && minAmount !== "")
            params.append("minAmount", minAmount);
        if (maxAmount !== undefined && maxAmount !== "")
            params.append("maxAmount", maxAmount);

        const response = await apiClient.get(
            API_ENDPOINTS.TRANSACTIONS.GET_ALL,
            { params }
        );

        return response.data;

    } catch (error) {
        console.error("Failed to fetch transactions:", error);
        throw error;
    }
};
const getTransactionById = async (transactionId) => {
    try {
        const response = await apiClient.get(
            API_ENDPOINTS.TRANSACTIONS.GET_BY_ID(transactionId)
        );

        return response.data;

    } catch (error) {
        console.error("Failed to fetch transaction details:", error);
        throw error;
    }
};

const transactionService = {
    getRecentTransactions,
    createTransaction,
    getAllTransactions,
    getTransactionById
};

export default transactionService;
