
import apiClient from "./apiClient";
import { API_ENDPOINTS } from "../utils/constants";

const getIssuesByCustomerId = async (customerId, page = 0, size = 10) => {
    try {
        if (!customerId) {
            throw new Error("Customer ID is required to fetch issues");
        }

        const response = await apiClient.get(
            API_ENDPOINTS.CUSTOMER_ISSUES.GET_BY_CUSTOMER_ID,
            {
                params: {
                    customerId,
                    page,
                    size,
                },
            }
        );

        return response.data;
    } catch (error) {
        console.error("Failed to fetch customer issues:", error);
        throw error;
    }
};

const createIssue = async (issueRequest) => {
    try {
        const response = await apiClient.post(
            API_ENDPOINTS.CUSTOMER_ISSUES.CREATE,
            issueRequest
        );
        return response.data;
    } catch (error) {
        console.error("Failed to create customer issue:", error);
        throw error;
    }
};
const getIssueById = async (issueId) => {
    try {
        if (!issueId) {
            throw new Error("Issue ID is required");
        }

        const response = await apiClient.get(
            API_ENDPOINTS.CUSTOMER_ISSUES.GET_BY_ID(issueId)
        );

        return response.data;
    } catch (error) {
        console.error("Failed to fetch customer issue:", error);
        throw error;
    }
};
const getAllIssues = async (page = 0, size = 10) => {
    try {
        const response = await apiClient.get(
            API_ENDPOINTS.CUSTOMER_ISSUES.GET_ALL,
            {
                params: { page, size }
            }
        );

        return response.data;
    } catch (error) {
        console.error("Failed to fetch all customer issues:", error);
        throw error;
    }
};
const assignIssue = async (issueId) => {
    try {
        const response = await apiClient.patch(
            API_ENDPOINTS.CUSTOMER_ISSUES.ASSIGN(issueId)
        );
        return response.data;
    } catch (error) {
        console.error("Failed to assign customer issue:", error);
        throw error;
    }
};
const updateIssueStatus = async (issueId, status) => {
    try {
        const response = await apiClient.patch(
            API_ENDPOINTS.CUSTOMER_ISSUES.UPDATE_STATUS(issueId),
            null,
            { params: { status } }
        );
        return response.data;
    } catch (error) {
        console.error("Failed to update customer issue status:", error);
        throw error;
    }
};
const resolveIssue = async (issueId, resolutionType, resolutionNotes) => {
    try {
        const response = await apiClient.patch(
            API_ENDPOINTS.CUSTOMER_ISSUES.RESOLVE(issueId),
            null,
            {
                params: {
                    resolutionType,
                    resolutionNotes
                }
            }
        );
        return response.data;
    } catch (error) {
        console.error("Failed to resolve customer issue:", error);
        throw error;
    }
};

const customerIssueService = {
    getIssuesByCustomerId,
    getIssueById,
    createIssue,
    getAllIssues,
    assignIssue,
    updateIssueStatus,
    resolveIssue
};

export default customerIssueService;

