package com.bankflow.customerissue.service;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.bankflow.customerissue.dto.CustomerIssueRequest;
import com.bankflow.customerissue.dto.CustomerIssueResponse;
import com.bankflow.customerissue.enums.IssueCategory;

@Service
public class CustomerIssueCreationService {

    private static final Logger logger =
            LoggerFactory.getLogger(CustomerIssueCreationService.class);

    private static final int MAX_DESCRIPTION_LENGTH = 2000;

    private final CustomerIssueService customerIssueService;

    public CustomerIssueCreationService(
            CustomerIssueService customerIssueService) {
        this.customerIssueService = customerIssueService;
    }

    public CustomerIssueResponse createEscalatedIssue(
            UUID customerId,
            UUID transactionId,
            IssueCategory category,
            String description) {

        validateRequest(customerId, category, description);

        try {
            CustomerIssueRequest request = new CustomerIssueRequest();

            request.setCustomerId(customerId);
            request.setTransactionId(transactionId);
            request.setCategory(category);
            request.setDescription(description);

            CustomerIssueResponse response =
                    customerIssueService.createEscalatedIssue(request);

            if (response == null || response.getIssueId() == null) {
                throw new IllegalStateException(
                        "Issue creation did not return a valid issue ID");
            }

            logger.info(
                    "Escalated customer issue created successfully. issueId={}",
                    response.getIssueId());

            return response;

        } catch (RuntimeException exception) {

            logger.error(
                    "Failed to create escalated customer issue. customerId={}",
                    customerId,
                    exception);

            throw exception;
        }
    }

    private void validateRequest(
            UUID customerId,
            IssueCategory category,
            String description) {

        if (customerId == null) {
            throw new IllegalArgumentException(
                    "Customer ID is required for issue creation");
        }

        if (category == null) {
            throw new IllegalArgumentException(
                    "Issue category is required");
        }

        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException(
                    "Issue description is required");
        }

        if (description.length() > MAX_DESCRIPTION_LENGTH) {
            throw new IllegalArgumentException(
                    "Issue description must not exceed "
                            + MAX_DESCRIPTION_LENGTH + " characters");
        }
    }
}