package com.bankflow.customerissue.service;

import com.bankflow.customerissue.dto.CustomerIssueRequest;
import com.bankflow.customerissue.dto.CustomerIssueResponse;
import com.bankflow.customerissue.enums.IssueStatus;
import com.bankflow.customerissue.enums.ResolutionType;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface CustomerIssueService {

    CustomerIssueResponse createIssue(CustomerIssueRequest request);

    CustomerIssueResponse createEscalatedIssue(
            CustomerIssueRequest request);

    CustomerIssueResponse getIssueById(UUID issueId);

    Page<CustomerIssueResponse> getAllIssues(int page, int size);

    Page<CustomerIssueResponse> getIssuesByCustomerId(
            UUID customerId, int page, int size);

    CustomerIssueResponse updateIssueStatus(
            UUID issueId, IssueStatus newStatus);

    CustomerIssueResponse assignIssueToOperator(UUID issueId);

    CustomerIssueResponse resolveIssue(
            UUID issueId,
            ResolutionType resolutionType,
            String resolutionNotes);
}