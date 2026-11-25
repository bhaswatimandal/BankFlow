
import apiClient from "./apiClient";
//import { API_ENDPOINTS } from "../utils/constants";
import { API_BASE_URL, API_ENDPOINTS } from "../utils/constants";

const getAccountCount = async () => {
    try {
        const response = await apiClient.get(
            API_ENDPOINTS.ACCOUNTS.GET_COUNT
        );
        return response.data;
    } catch (error) {
        console.error("Failed to fetch account count:", error);
        throw error;
    }
};

const getAccountsByCustomerId = async (customerId) => {
    try {
        const response = await apiClient.get(
            `${API_ENDPOINTS.ACCOUNTS.GET_BY_CUSTOMER_ID}/${customerId}`
        );
        return response.data;
    } catch (error) {
        console.error("Failed to fetch customer accounts:", error);
        throw error;
    }
};

const getAccountByAccountNumber = async (accountNumber) => {
    try {
        const response = await apiClient.get(
            `${API_ENDPOINTS.ACCOUNTS.GET_BY_ACCOUNT_NUMBER}/${encodeURIComponent(accountNumber)}`
        );
        return response.data;
    } catch (error) {
        console.error("Failed to lookup recipient account:", error);
        throw error;
    }
};
console.log("FULL API_ENDPOINTS:", API_ENDPOINTS);
console.log("ACCOUNTS CONFIG:", API_ENDPOINTS.ACCOUNTS);
const openAccount = async (accountType) => {
    try {
        console.log("ACCOUNT CREATE ENDPOINT:",
            API_ENDPOINTS.ACCOUNTS.CREATE
        );

        console.log("ACCOUNT SERVICE REQUEST:",
            API_BASE_URL,
            API_ENDPOINTS.ACCOUNTS.CREATE
        );

        const response = await apiClient.post(
            API_ENDPOINTS.ACCOUNTS.CREATE,
            { accountType }
        );

        return response.data;
    } catch (error) {
        console.error("Failed to open account:", error);
        throw error;
    }
};

const getAllAccounts = async () => {
    try {
        const response = await apiClient.get(
            `${API_ENDPOINTS.ACCOUNTS.GET_ALL}/admin/all`
        );
        return response.data;
    } catch (error) {
        console.error("Failed to fetch all accounts:", error);
        throw error;
    }
};
const accountService = {
    getAccountCount,
    getAccountsByCustomerId,
    getAccountByAccountNumber,
	openAccount,
	getAllAccounts
};


export default accountService;
