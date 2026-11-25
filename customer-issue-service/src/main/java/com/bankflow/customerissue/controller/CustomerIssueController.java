package com.bankflow.customerissue.controller;

import com.bankflow.customerissue.dto.CustomerIssueRequest;
import com.bankflow.customerissue.dto.CustomerIssueResponse;
import com.bankflow.customerissue.enums.IssueStatus;
import com.bankflow.customerissue.enums.ResolutionType;
import com.bankflow.customerissue.service.CustomerIssueService;
import com.bankflow.customerissue.utils.CustomerIssueConstants;

import jakarta.validation.Valid;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(CustomerIssueConstants.CUSTOMER_ISSUE_API_PATH)
public class CustomerIssueController {

    private final CustomerIssueService customerIssueService;

    public CustomerIssueController(
            CustomerIssueService customerIssueService) {
        this.customerIssueService = customerIssueService;
    }

    // ------------------------------------------------
    // CUSTOMER OPERATIONS
    // ------------------------------------------------

    /**
     * Creates a new customer issue.
     *
     * Only authenticated customers can create issues.
     * Customer ownership and initial status are controlled
     * by the service layer.
     */
    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<CustomerIssueResponse> createIssue(
            @Valid @RequestBody CustomerIssueRequest request) {

        CustomerIssueResponse response =
                customerIssueService.createIssue(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    /**
     * Retrieves an issue belonging to the authenticated customer.
     */
    @GetMapping("/{issueId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<CustomerIssueResponse> getIssueById(
            @PathVariable(
                    CustomerIssueConstants.ISSUE_ID_PATH_VARIABLE)
            UUID issueId) {

        CustomerIssueResponse response =
                customerIssueService.getIssueById(issueId);

        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves issues belonging to a specific customer.
     *
     * Customer ownership is verified by the service layer.
     */
    @GetMapping(params = CustomerIssueConstants.CUSTOMER_ID_PARAM)
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Page<CustomerIssueResponse>> getIssuesByCustomerId(
            @RequestParam(CustomerIssueConstants.CUSTOMER_ID_PARAM)
            UUID customerId,

            @RequestParam(
                    defaultValue = CustomerIssueConstants.DEFAULT_PAGE)
            int page,

            @RequestParam(
                    defaultValue = CustomerIssueConstants.DEFAULT_PAGE_SIZE)
            int size) {

        Page<CustomerIssueResponse> response =
                customerIssueService.getIssuesByCustomerId(
                        customerId, page, size);

        return ResponseEntity.ok(response);
    }

    // ------------------------------------------------
    // INTERNAL WORKFLOW OPERATIONS
    // ------------------------------------------------

    /**
     * Retrieves all customer issues.
     *
     * Only operators and administrators can access
     * the internal issue management list.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('OPERATOR', 'ADMIN')")
    public ResponseEntity<Page<CustomerIssueResponse>> getAllIssues(
            @RequestParam(
                    defaultValue = CustomerIssueConstants.DEFAULT_PAGE)
            int page,

            @RequestParam(
                    defaultValue = CustomerIssueConstants.DEFAULT_PAGE_SIZE)
            int size) {

        Page<CustomerIssueResponse> response =
                customerIssueService.getAllIssues(page, size);

        return ResponseEntity.ok(response);
    }

    /**
     * Updates the status of an issue.
     *
     * Admin, AI Service and Operator can access this endpoint.
     * Exact transition permissions are enforced by the service layer.
     */
    @PatchMapping(CustomerIssueConstants.UPDATE_ISSUE_STATUS_PATH)
    @PreAuthorize("hasAnyRole('ADMIN', 'AI_SERVICE', 'OPERATOR')")
    public ResponseEntity<CustomerIssueResponse> updateIssueStatus(
            @PathVariable(
                    CustomerIssueConstants.ISSUE_ID_PATH_VARIABLE)
            UUID issueId,

            @RequestParam(CustomerIssueConstants.STATUS_PARAM)
            IssueStatus status) {

        CustomerIssueResponse response =
                customerIssueService.updateIssueStatus(
                        issueId, status);

        return ResponseEntity.ok(response);
    }

    /**
     * Assigns an issue to a human operator.
     *
     * Only operators and administrators can perform assignment.
     */
    @PatchMapping(CustomerIssueConstants.ASSIGN_ISSUE_PATH)
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ResponseEntity<CustomerIssueResponse> assignIssueToOperator(
            @PathVariable(
                    CustomerIssueConstants.ISSUE_ID_PATH_VARIABLE)
            UUID issueId) {

        CustomerIssueResponse response =
                customerIssueService.assignIssueToOperator(issueId);

        return ResponseEntity.ok(response);
    }

    /**
     * Records an AI or human resolution.
     *
     * Exact resolution permissions are enforced by the service layer.
     */
    @PatchMapping(CustomerIssueConstants.RESOLVE_ISSUE_PATH)
    @PreAuthorize("hasAnyRole('OPERATOR', 'ADMIN', 'AI_SERVICE')")
    public ResponseEntity<CustomerIssueResponse> resolveIssue(
            @PathVariable(
                    CustomerIssueConstants.ISSUE_ID_PATH_VARIABLE)
            UUID issueId,

            @RequestParam(CustomerIssueConstants.RESOLUTION_TYPE_PARAM)
            ResolutionType resolutionType,

            @RequestParam(
                    value = CustomerIssueConstants.RESOLUTION_NOTES_PARAM,
                    required = false)
            String resolutionNotes) {

        CustomerIssueResponse response =
                customerIssueService.resolveIssue(
                        issueId, resolutionType, resolutionNotes);

        return ResponseEntity.ok(response);
    }
}