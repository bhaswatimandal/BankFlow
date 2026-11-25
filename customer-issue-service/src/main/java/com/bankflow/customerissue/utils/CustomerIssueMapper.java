package com.bankflow.customerissue.utils;

import com.bankflow.customerissue.dto.CustomerIssueRequest;
import com.bankflow.customerissue.dto.CustomerIssueResponse;
import com.bankflow.customerissue.entity.CustomerIssue;
import com.bankflow.customerissue.enums.IssuePriority;
import com.bankflow.customerissue.enums.IssueStatus;

public final class CustomerIssueMapper {

    private CustomerIssueMapper() {
        throw new UnsupportedOperationException(
                "Utility class cannot be instantiated");
    }

    public static CustomerIssue toEntity(CustomerIssueRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Issue request is required");
        }

        CustomerIssue issue = new CustomerIssue();

        issue.setTransactionId(request.getTransactionId());
        issue.setCategory(request.getCategory());
        issue.setDescription(request.getDescription());

        issue.setPriority(IssuePriority.MEDIUM);
        issue.setStatus(IssueStatus.OPEN);

        return issue;
    }

    public static CustomerIssueResponse toResponse(CustomerIssue issue) {

        if (issue == null) {
            throw new IllegalArgumentException(
                    "Customer issue is required");
        }

        CustomerIssueResponse response = new CustomerIssueResponse();

        response.setIssueId(issue.getIssueId());
        response.setCustomerId(issue.getCustomerId());
        response.setTransactionId(issue.getTransactionId());
        response.setCategory(issue.getCategory());
        response.setDescription(issue.getDescription());
        response.setPriority(issue.getPriority());
        response.setStatus(issue.getStatus());
        response.setResolutionType(issue.getResolutionType());
        response.setAiConfidence(issue.getAiConfidence());
        response.setAssignedOperator(issue.getAssignedOperator());
        response.setResolutionNotes(issue.getResolutionNotes());
        response.setCreatedAt(issue.getCreatedAt());
        response.setUpdatedAt(issue.getUpdatedAt());

        return response;
    }
}