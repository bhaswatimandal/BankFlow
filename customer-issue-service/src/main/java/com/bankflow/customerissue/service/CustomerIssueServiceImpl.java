package com.bankflow.customerissue.service;

import com.bankflow.customerissue.dto.CustomerIssueRequest;
import com.bankflow.customerissue.dto.CustomerIssueResponse;
import com.bankflow.customerissue.entity.CustomerIssue;
import com.bankflow.customerissue.enums.IssueStatus;
import com.bankflow.customerissue.enums.ResolutionType;
import com.bankflow.customerissue.exception.CustomerIssueNotFoundException;
import com.bankflow.customerissue.repository.CustomerIssueRepository;
import com.bankflow.customerissue.security.CustomerAuthorizationService;
import com.bankflow.customerissue.utils.CustomerIssueConstants;
import com.bankflow.customerissue.utils.CustomerIssueMapper;
import com.bankflow.customerissue.dto.CustomerIssueEvent;
import com.bankflow.customerissue.dto.CustomerIssueEventType;

import java.time.Instant;

import org.springframework.context.ApplicationEventPublisher;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CustomerIssueServiceImpl implements CustomerIssueService {

    private static final Logger logger =
            LoggerFactory.getLogger(CustomerIssueServiceImpl.class);

    private static final Map<IssueStatus, Set<IssueStatus>> ALLOWED_TRANSITIONS =
            createAllowedTransitions();

    private final CustomerIssueRepository customerIssueRepository;
    private final CustomerAuthorizationService customerAuthorizationService;
    private final ApplicationEventPublisher applicationEventPublisher;

    public CustomerIssueServiceImpl(
            CustomerIssueRepository customerIssueRepository,
            CustomerAuthorizationService customerAuthorizationService,
            ApplicationEventPublisher applicationEventPublisher) {

        this.customerIssueRepository = customerIssueRepository;
        this.customerAuthorizationService = customerAuthorizationService;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    @Override
    public CustomerIssueResponse createIssue(CustomerIssueRequest request) {
        return createIssueWithStatus(request, IssueStatus.OPEN);
    }

    @Override
    public CustomerIssueResponse createEscalatedIssue(
            CustomerIssueRequest request) {

        return createIssueWithStatus(request, IssueStatus.ESCALATED);
    }

    private CustomerIssueResponse createIssueWithStatus(
            CustomerIssueRequest request,
            IssueStatus initialStatus) {

        if (request == null) {
            throw new IllegalArgumentException(
                    CustomerIssueConstants.INVALID_ISSUE_REQUEST_MESSAGE);
        }

        UUID authenticatedCustomerId =
                customerAuthorizationService.getAuthenticatedCustomerId();

        customerAuthorizationService.validateCustomerOwnership(
                request.getCustomerId());

        // Prevent duplicate active issues for the same transaction and category.
        if (request.getTransactionId() != null) {

            boolean duplicateExists =
                    customerIssueRepository
                            .existsByCustomerIdAndTransactionIdAndCategoryAndStatusIn(
                                    authenticatedCustomerId,
                                    request.getTransactionId(),
                                    request.getCategory(),
                                    CustomerIssueConstants.ACTIVE_ISSUE_STATUSES
                            );
          

            if (duplicateExists) {
                throw new IllegalArgumentException(
                        "An active issue already exists for this transaction and category.");
            }
        }

        CustomerIssue issue = CustomerIssueMapper.toEntity(request);

        // Ownership and initial status are controlled by the service.
        issue.setCustomerId(authenticatedCustomerId);
        issue.setStatus(initialStatus);

        CustomerIssue savedIssue =
                customerIssueRepository.save(issue);
        publishCustomerIssueEvent(
                savedIssue,
                CustomerIssueEventType.CUSTOMER_ISSUE_CREATED
        );

        logger.info(
                "Customer issue created successfully. Issue ID: {}, Status: {}",
                savedIssue.getIssueId(),
                savedIssue.getStatus());

        return CustomerIssueMapper.toResponse(savedIssue);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerIssueResponse getIssueById(UUID issueId) {

        UUID authenticatedCustomerId =
                customerAuthorizationService.getAuthenticatedCustomerId();

        if (issueId == null) {
            throw new IllegalArgumentException(
                    CustomerIssueConstants.INVALID_ISSUE_ID_MESSAGE);
        }

        CustomerIssue issue = customerIssueRepository
                .findByIssueIdAndCustomerId(issueId, authenticatedCustomerId)
                .orElseThrow(() -> new CustomerIssueNotFoundException(
                        CustomerIssueConstants.ISSUE_NOT_FOUND_MESSAGE));

        return CustomerIssueMapper.toResponse(issue);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerIssueResponse> getAllIssues(int page, int size) {

        requireAnyAuthority("ROLE_OPERATOR", "ROLE_ADMIN");

        validatePagination(page, size);

        Pageable pageable = createPageable(page, size);

        return customerIssueRepository.findAll(pageable)
                .map(CustomerIssueMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerIssueResponse> getIssuesByCustomerId(
            UUID customerId, int page, int size) {

        customerAuthorizationService.validateCustomerOwnership(customerId);

        validatePagination(page, size);

        Pageable pageable = createPageable(page, size);

        return customerIssueRepository
                .findByCustomerId(customerId, pageable)
                .map(CustomerIssueMapper::toResponse);
    }

    /**
     * Updates an issue's workflow status.
     * Only authorized internal users or services can perform this operation.
     */
    @Override
    public CustomerIssueResponse updateIssueStatus(
            UUID issueId, IssueStatus newStatus) {

        if (issueId == null || newStatus == null) {
            throw new IllegalArgumentException(
                    CustomerIssueConstants.INVALID_STATUS_UPDATE_MESSAGE);
        }

        // AI workflow transitions.
        if (newStatus == IssueStatus.AI_ANALYZING
                || newStatus == IssueStatus.AI_RESPONDED
                || newStatus == IssueStatus.ESCALATED) {

            requireAnyAuthority("ROLE_AI_SERVICE", "ROLE_ADMIN");
        }

        // Human resolution completion and closure.
        else if (newStatus == IssueStatus.RESOLVED
                || newStatus == IssueStatus.CLOSED) {

            requireAnyAuthority("ROLE_OPERATOR", "ROLE_ADMIN");
        }

        // Other transitions must use dedicated operations.
        else {
            throw new AccessDeniedException(
                    CustomerIssueConstants.INTERNAL_ACCESS_DENIED_MESSAGE);
        }

        CustomerIssue issue = findIssueById(issueId);

        IssueStatus currentStatus = issue.getStatus();

        validateStatusTransition(currentStatus, newStatus);

        // RESOLVED is permitted for an operator only after HUMAN_RESOLVED.
        if (newStatus == IssueStatus.RESOLVED
                && currentStatus != IssueStatus.HUMAN_RESOLVED) {

            throw new IllegalArgumentException(
                    CustomerIssueConstants.INVALID_STATUS_TRANSITION_MESSAGE);
        }

        issue.setStatus(newStatus);

        CustomerIssue updatedIssue =
                customerIssueRepository.save(issue);
        
        if (newStatus == IssueStatus.ESCALATED) {

            publishCustomerIssueEvent(
                    updatedIssue,
                    CustomerIssueEventType.CUSTOMER_ISSUE_ESCALATED
            );

        } else if (newStatus == IssueStatus.RESOLVED) {

            publishCustomerIssueEvent(
                    updatedIssue,
                    CustomerIssueEventType.CUSTOMER_ISSUE_RESOLVED
            );

        } else if (newStatus == IssueStatus.CLOSED) {

            publishCustomerIssueEvent(
                    updatedIssue,
                    CustomerIssueEventType.CUSTOMER_ISSUE_CLOSED
            );
        }

        logger.info(
                "Issue status updated. issueId={}, oldStatus={}, newStatus={}",
                issueId, currentStatus, newStatus);

        return CustomerIssueMapper.toResponse(updatedIssue);
    }

    /**
     * Assigns an escalated or open issue to a human operator.
     */
    @Override
    public CustomerIssueResponse assignIssueToOperator(UUID issueId) {

        String operatorId = getAuthenticatedOperatorId();

        if (issueId == null) {
            throw new IllegalArgumentException(
                    CustomerIssueConstants.INVALID_ISSUE_ID_MESSAGE);
        }

        CustomerIssue issue = findIssueById(issueId);

        if (issue.getStatus() != IssueStatus.ESCALATED
                && issue.getStatus() != IssueStatus.OPEN) {

            throw new IllegalArgumentException(
                    CustomerIssueConstants.INVALID_OPERATOR_ASSIGNMENT_STATUS_MESSAGE);
        }

        issue.setAssignedOperator(operatorId);
        issue.setStatus(IssueStatus.HUMAN_ASSIGNED);

        CustomerIssue updatedIssue =
                customerIssueRepository.save(issue);
        
        publishCustomerIssueEvent(
                updatedIssue,
                CustomerIssueEventType.CUSTOMER_ISSUE_ASSIGNED
        );

        // Do not log operator identity.
        logger.info(
                "Issue assigned successfully. Issue ID: {}",
                issueId);

        return CustomerIssueMapper.toResponse(updatedIssue);
    }

    /**
     * Records the outcome of an AI or human resolution attempt.
     */
    @Override
    public CustomerIssueResponse resolveIssue(
            UUID issueId,
            ResolutionType resolutionType,
            String resolutionNotes) {

        if (issueId == null || resolutionType == null) {
            throw new IllegalArgumentException(
                    CustomerIssueConstants.INVALID_RESOLUTION_MESSAGE);
        }

        switch (resolutionType) {

            case AI_RESOLVED ->
                    requireAnyAuthority("ROLE_AI_SERVICE", "ROLE_ADMIN");

            case HUMAN_RESOLVED, UNRESOLVED ->
                    requireAnyAuthority("ROLE_OPERATOR", "ROLE_ADMIN");
        }

        CustomerIssue issue = findIssueById(issueId);

        switch (resolutionType) {

            case AI_RESOLVED -> {

                if (issue.getStatus() != IssueStatus.AI_RESPONDED) {
                    throw new IllegalArgumentException(
                            CustomerIssueConstants.INVALID_AI_RESOLUTION_STATUS_MESSAGE);
                }

                issue.setStatus(IssueStatus.RESOLVED);
            }

            case HUMAN_RESOLVED -> {

                if (issue.getStatus() != IssueStatus.HUMAN_ASSIGNED) {
                    throw new IllegalArgumentException(
                            CustomerIssueConstants.INVALID_HUMAN_RESOLUTION_STATUS_MESSAGE);
                }

                issue.setStatus(IssueStatus.HUMAN_RESOLVED);
            }

            case UNRESOLVED -> {

                if (issue.getStatus() != IssueStatus.HUMAN_ASSIGNED) {
                    throw new IllegalArgumentException(
                            CustomerIssueConstants.INVALID_UNRESOLVED_STATUS_MESSAGE);
                }

                // The issue remains active and requires further investigation.
                issue.setStatus(IssueStatus.ESCALATED);
            }
        }

        issue.setResolutionType(resolutionType);
        issue.setResolutionNotes(resolutionNotes);

        CustomerIssue updatedIssue =
                customerIssueRepository.save(issue);
        if (resolutionType == ResolutionType.AI_RESOLVED) {

            publishCustomerIssueEvent(
                    updatedIssue,
                    CustomerIssueEventType.CUSTOMER_ISSUE_RESOLVED
            );

        } else if (resolutionType == ResolutionType.UNRESOLVED) {

            publishCustomerIssueEvent(
                    updatedIssue,
                    CustomerIssueEventType.CUSTOMER_ISSUE_ESCALATED
            );
        }

        logger.info(
                "Issue resolution recorded. Issue ID: {}, Resolution Type: {}",
                issueId, resolutionType);

        return CustomerIssueMapper.toResponse(updatedIssue);
    }

    private CustomerIssue findIssueById(UUID issueId) {

        return customerIssueRepository.findById(issueId)
                .orElseThrow(() -> new CustomerIssueNotFoundException(
                        CustomerIssueConstants.ISSUE_NOT_FOUND_MESSAGE));
    }

    private void validatePagination(int page, int size) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    CustomerIssueConstants.INVALID_PAGE_MESSAGE);
        }

        if (size < CustomerIssueConstants.MIN_PAGE_SIZE
                || size > CustomerIssueConstants.MAX_PAGE_SIZE) {

            throw new IllegalArgumentException(
                    CustomerIssueConstants.INVALID_PAGE_SIZE_MESSAGE);
        }
    }

    private Pageable createPageable(int page, int size) {

        Sort sort = Sort.by(
                Sort.Order.desc("createdAt"),
                Sort.Order.desc("issueId")
        );

        return PageRequest.of(page, size, sort);
    }

    private void validateStatusTransition(
            IssueStatus currentStatus, IssueStatus newStatus) {

        if (currentStatus == newStatus) {
            throw new IllegalArgumentException(
                    CustomerIssueConstants.INVALID_STATUS_TRANSITION_MESSAGE);
        }

        Set<IssueStatus> allowedStatuses =
                ALLOWED_TRANSITIONS.getOrDefault(
                        currentStatus, EnumSet.noneOf(IssueStatus.class));

        if (!allowedStatuses.contains(newStatus)) {
            throw new IllegalArgumentException(
                    CustomerIssueConstants.INVALID_STATUS_TRANSITION_MESSAGE);
        }
    }

    private static Map<IssueStatus, Set<IssueStatus>>
    createAllowedTransitions() {

        Map<IssueStatus, Set<IssueStatus>> transitions =
                new EnumMap<>(IssueStatus.class);

        transitions.put(
                IssueStatus.OPEN,
                EnumSet.of(
                        IssueStatus.AI_ANALYZING,
                        IssueStatus.HUMAN_ASSIGNED
                )
        );

        transitions.put(
                IssueStatus.AI_ANALYZING,
                EnumSet.of(
                        IssueStatus.AI_RESPONDED,
                        IssueStatus.ESCALATED
                )
        );

        transitions.put(
        	    IssueStatus.AI_RESPONDED,
        	    EnumSet.of(
        	        IssueStatus.RESOLVED,
        	        IssueStatus.ESCALATED
        	    )
        	);

        transitions.put(
                IssueStatus.ESCALATED,
                EnumSet.of(IssueStatus.HUMAN_ASSIGNED)
        );

        transitions.put(
                IssueStatus.HUMAN_ASSIGNED,
                EnumSet.noneOf(IssueStatus.class)
        );

        transitions.put(
                IssueStatus.HUMAN_RESOLVED,
                EnumSet.of(IssueStatus.RESOLVED)
        );

        transitions.put(
                IssueStatus.RESOLVED,
                EnumSet.of(IssueStatus.CLOSED)
        );

        transitions.put(
                IssueStatus.CLOSED,
                EnumSet.noneOf(IssueStatus.class)
        );

        return transitions;
    }

    private String getAuthenticatedOperatorId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {

            throw new AccessDeniedException(
                    CustomerIssueConstants.INTERNAL_ACCESS_DENIED_MESSAGE);
        }

        boolean authorized = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_OPERATOR")
                                || authority.getAuthority().equals("ROLE_ADMIN"));

        if (!authorized) {
            throw new AccessDeniedException(
                    CustomerIssueConstants.INTERNAL_ACCESS_DENIED_MESSAGE);
        }

        String operatorId = jwtAuthentication.getToken().getSubject();

        if (operatorId == null || operatorId.isBlank()) {
            throw new AccessDeniedException(
                    CustomerIssueConstants.INTERNAL_ACCESS_DENIED_MESSAGE);
        }

        return operatorId;
    }

    private boolean hasAuthority(String authority) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        return authentication.getAuthorities()
                .stream()
                .anyMatch(grantedAuthority ->
                        authority.equals(grantedAuthority.getAuthority()));
    }

    private void requireAnyAuthority(String... authorities) {

        for (String authority : authorities) {
            if (hasAuthority(authority)) {
                return;
            }
        }

        throw new AccessDeniedException(
                CustomerIssueConstants.INTERNAL_ACCESS_DENIED_MESSAGE);
    }
    
    private void publishCustomerIssueEvent(
            CustomerIssue issue,
            CustomerIssueEventType eventType) {

        try {

            CustomerIssueEvent event = new CustomerIssueEvent(

                    UUID.randomUUID(),

                    issue.getIssueId().toString(),

                    issue.getCustomerId().toString(),

                    eventType.name(),

                    issue.getStatus().name(),

                    Instant.now()
            );

            applicationEventPublisher.publishEvent(event);

            logger.info(
                    "Customer issue event registered. IssueId: {}, EventType: {}",
                    issue.getIssueId(),
                    eventType
            );

        } catch (Exception exception) {

            logger.error(
                    "Failed to register customer issue event. IssueId: {}, EventType: {}",
                    issue.getIssueId(),
                    eventType,
                    exception
            );
        }
    }
}