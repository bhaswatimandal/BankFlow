
package com.bankflow.customerissue.utils;

import java.util.List;

import com.bankflow.customerissue.enums.IssueStatus;

public final class CustomerIssueConstants {

    private CustomerIssueConstants() {
        // Utility class
    }

    public static final String CUSTOMER_ISSUE_API_PATH =
            "/api/v1/customer-issues";

    public static final String ISSUE_ID_PATH_VARIABLE =
            "issueId";

    public static final String CUSTOMER_ID_PARAM =
            "customerId";

    public static final String TRANSACTION_ID_PARAM =
            "transactionId";

    public static final String DEFAULT_PAGE = "0";

    public static final String DEFAULT_PAGE_SIZE = "10";
    
    public static final String PAGE_PARAM = "page";
    public static final String SIZE_PARAM = "size";
    
    public static final int MIN_PAGE_SIZE = 1;
    public static final int MAX_PAGE_SIZE = 100;
    public static final String INVALID_PAGE_MESSAGE =
            "Page number cannot be negative";
    public static final String INVALID_PAGE_SIZE_MESSAGE =
            "Page size must be between 1 and 100";
    
    public static final String CUSTOMER_ASSISTANT_API_PATH =
            "/api/v1/customer-assistant";

    public static final String CUSTOMER_ASSISTANT_CHAT_PATH =
            "/chat";
    public static final String[] ESCALATION_KEYWORDS = {

            // Explicit human support requests
            "human agent",
            "support agent",
            "speak to a person",
            "speak to a human",
            "talk to a human",
            "talk to a person",
            "connect me to an agent",
            "customer support representative",

            // Fraud and unauthorized activity reports
            "report fraud",
            "suspected fraud",
            "suspect fraud",
            "unauthorized transaction",
            "unauthorised transaction",
            "unauthorized payment",
            "unauthorised payment",
            "without my permission",
            "without my authorization",
            "someone used my card",
            "someone accessed my account",
            "account compromised",
            "account hacked",

            // Card and account security
            "card has been stolen",
            "card stolen",
            "lost my card",
            "money stolen",
            "money deducted without permission",
            "money missing",

            // Disputes and complaints
            "raise a dispute",
            "file a dispute",
            "dispute a transaction",
            "file a complaint",
            "raise a complaint",
            "formal complaint",
            "scam",
            
         // Failed transaction with financial impact
            "money deducted but transaction failed",
            "amount deducted but transaction failed",
            "debited but transaction failed",
            "amount debited but transaction unsuccessful",
            "transaction failed but money deducted",
    };
    
    public static final String TRANSACTION_BY_ID_PATH =
            "/api/v1/transactions/{transactionId}";
    
    public static final String RECENT_TRANSACTIONS_PATH =
            "/api/v1/transactions/recent";

    public static final String ACCOUNT_IDS_PARAM = "accountIds";

    public static final String LIMIT_PARAM = "limit";
    
    public static final String JWT_CUSTOMER_ID_CLAIM = "customerId";
    
    
    public static final String INVALID_ISSUE_REQUEST_MESSAGE =
            "Invalid customer issue request";

    public static final String INVALID_ISSUE_ID_MESSAGE =
            "Invalid issue ID";

    public static final String ISSUE_NOT_FOUND_MESSAGE =
            "Customer issue not found";

    public static final String INVALID_STATUS_UPDATE_MESSAGE =
            "Invalid issue status update request";

    public static final String INVALID_STATUS_TRANSITION_MESSAGE =
            "The requested issue status transition is not allowed";

    public static final String INVALID_OPERATOR_ASSIGNMENT_MESSAGE =
            "Invalid operator assignment request";

    public static final String INVALID_OPERATOR_ASSIGNMENT_STATUS_MESSAGE =
            "Issue cannot be assigned to an operator in its current status";

    public static final String INVALID_RESOLUTION_MESSAGE =
            "Invalid issue resolution request";

    public static final String INVALID_AI_RESOLUTION_STATUS_MESSAGE =
            "AI cannot resolve an issue in its current status";

    public static final String INVALID_HUMAN_RESOLUTION_STATUS_MESSAGE =
            "Human resolution is not allowed in the current status";

    public static final String INVALID_UNRESOLVED_STATUS_MESSAGE =
            "Issue cannot be marked unresolved in its current status";

    public static final String INTERNAL_ACCESS_DENIED_MESSAGE =
            "You are not authorized to perform this operation";
    
    public static final String UPDATE_ISSUE_STATUS_PATH =
            "/{issueId}/status";

    public static final String ASSIGN_ISSUE_PATH =
            "/{issueId}/assign";

    public static final String RESOLVE_ISSUE_PATH =
            "/{issueId}/resolve";

    public static final String STATUS_PARAM = "status";

    public static final String OPERATOR_ID_PARAM = "operatorId";

    public static final String RESOLUTION_TYPE_PARAM = "resolutionType";

    public static final String RESOLUTION_NOTES_PARAM = "resolutionNotes";
    
    public static final List<IssueStatus> ACTIVE_ISSUE_STATUSES = List.of(
            IssueStatus.OPEN,
            IssueStatus.AI_ANALYZING,
            IssueStatus.AI_RESPONDED,
            IssueStatus.ESCALATED,
            IssueStatus.HUMAN_ASSIGNED,
            IssueStatus.HUMAN_RESOLVED
    );
    
    
}
