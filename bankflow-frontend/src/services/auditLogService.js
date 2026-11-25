
import apiClient from "./apiClient";
import { API_ENDPOINTS } from "../utils/constants";

const getAuditLogs = async ({
    page = 0,
    size = 20,
    serviceName,
    eventType,
    actorType,
    outcome
} = {}) => {
    try {
        const params = {
            page,
            size,
            sort: "eventTimestamp,desc"
        };

        if (serviceName) params.serviceName = serviceName;
        if (eventType) params.eventType = eventType;
        if (actorType) params.actorType = actorType;
        if (outcome) params.outcome = outcome;

        const response = await apiClient.get(
            API_ENDPOINTS.AUDIT_LOGS.GET_ALL,
            { params }
        );

        return response.data;

    } catch (error) {
        console.error("Failed to fetch audit logs:", error);
        throw error;
    }
};

const auditLogService = {
    getAuditLogs
};

export default auditLogService;
