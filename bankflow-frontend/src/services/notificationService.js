
import apiClient from "./apiClient";
import { API_ENDPOINTS } from "../utils/constants";

const getNotifications = async (customerId, page = 0, size = 10) => {
    try {
        const response = await apiClient.get(
            API_ENDPOINTS.NOTIFICATIONS.GET_ALL,
            {
                params: { customerId, page, size }
            }
        );

        return response.data;
    } catch (error) {
        console.error("Failed to fetch notifications:", error);
        throw error;
    }
};

const getUnreadNotifications = async (
    customerId,
    page = 0,
    size = 10
) => {
    try {
        const response = await apiClient.get(
            API_ENDPOINTS.NOTIFICATIONS.GET_UNREAD,
            {
                params: { customerId, page, size }
            }
        );

        return response.data;
    } catch (error) {
        console.error("Failed to fetch unread notifications:", error);
        throw error;
    }
};

const markAsRead = async (customerId, notificationId) => {
    try {
        const response = await apiClient.patch(
            API_ENDPOINTS.NOTIFICATIONS.MARK_READ(notificationId),
            null,
            {
                params: { customerId }
            }
        );

        return response.data;
    } catch (error) {
        console.error("Failed to mark notification as read:", error);
        throw error;
    }
};

const notificationService = {
    getNotifications,
    getUnreadNotifications,
    markAsRead
};

export default notificationService;
