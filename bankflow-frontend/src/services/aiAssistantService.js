
import apiClient from "./apiClient";
import { API_ENDPOINTS } from "../utils/constants";

const sendMessage = async (message) => {
    try {
        if (!message || !message.trim()) {
            throw new Error("Message cannot be empty");
        }

        const response = await apiClient.post(
            API_ENDPOINTS.CUSTOMER_ASSISTANT.CHAT,
            { message: message.trim() }
        );

        return response.data;
    } catch (error) {
        console.error("Failed to send AI assistant message:", error);
        throw error;
    }
};

const aiAssistantService = {
    sendMessage
};

export default aiAssistantService;
