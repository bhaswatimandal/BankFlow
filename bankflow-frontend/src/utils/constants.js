
export const API_BASE_URL = "http://localhost:8090";

export const API_ENDPOINTS = {
    AUTH: {
        LOGIN: "/api/v1/auth/login",
        REGISTER: "/api/v1/auth/register",
		GET_CUSTOMER_BY_ID: (customerId) =>
		       `/api/v1/auth/customers/${customerId}`,
    },
	TRANSACTIONS: {
	    CREATE: "/api/v1/transactions",
	    GET_ALL: "/api/v1/transactions",
	    GET_BY_ID: (transactionId) =>
	        `/api/v1/transactions/${transactionId}`,
	    GET_RECENT: "/api/v1/transactions/recent"
	},
	CUSTOMER_ISSUES: {
	    GET_BY_CUSTOMER_ID: "/api/v1/customer-issues",
	    CREATE: "/api/v1/customer-issues",
	},
	ACCOUNTS: {
	    GET_COUNT: "/api/v1/accounts/admin/count",
	    GET_ALL: "/api/v1/accounts",
	    GET_BY_CUSTOMER_ID: "/api/v1/accounts/customer",
	    GET_BY_ACCOUNT_NUMBER: "/api/v1/accounts/number",
	    CREATE: "/api/v1/accounts"
	},
	FRAUD: {
	        GET_ALERTS: "/api/v1/fraud/alerts",
	    },
		NOTIFICATIONS: {
		    GET_ALL: "/api/v1/notifications",
		    GET_UNREAD: "/api/v1/notifications/unread",
		    MARK_READ: (notificationId) =>
		        `/api/v1/notifications/${notificationId}/read`
		},
		CUSTOMER_ISSUES: {
		    GET_BY_CUSTOMER_ID: "/api/v1/customer-issues",
		    GET_ALL: "/api/v1/customer-issues",
		    CREATE: "/api/v1/customer-issues",
		    GET_BY_ID: (issueId) => `/api/v1/customer-issues/${issueId}`,
		    ASSIGN: (issueId) => `/api/v1/customer-issues/${issueId}/assign`,
		    UPDATE_STATUS: (issueId) => `/api/v1/customer-issues/${issueId}/status`,
		    RESOLVE: (issueId) => `/api/v1/customer-issues/${issueId}/resolve`
		},
		CUSTOMER_ASSISTANT: {
		    CHAT: "/api/v1/customer-assistant/chat"
		},
		CUSTOMERS: {
			GET_COUNT: "/api/v1/auth/admin/customers/count",
			  GET_ALL: "/api/v1/auth/admin/customers"
		},
		AUDIT_LOGS: {
		    GET_ALL: "/api/v1/audit-logs"
		},
};



