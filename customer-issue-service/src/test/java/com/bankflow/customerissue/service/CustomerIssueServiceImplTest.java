
package com.bankflow.customerissue.service;

import com.bankflow.customerissue.dto.CustomerIssueEvent;
import com.bankflow.customerissue.dto.CustomerIssueRequest;
import com.bankflow.customerissue.dto.CustomerIssueResponse;
import com.bankflow.customerissue.entity.CustomerIssue;
import com.bankflow.customerissue.enums.IssueCategory;
import com.bankflow.customerissue.enums.IssueStatus;
import com.bankflow.customerissue.enums.ResolutionType;
import com.bankflow.customerissue.exception.CustomerIssueNotFoundException;
import com.bankflow.customerissue.repository.CustomerIssueRepository;
import com.bankflow.customerissue.security.CustomerAuthorizationService;
import com.bankflow.customerissue.utils.CustomerIssueConstants;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerIssueServiceImplTest {

    @Mock
    private CustomerIssueRepository customerIssueRepository;

    @Mock
    private CustomerAuthorizationService customerAuthorizationService;

    @Mock
    private ApplicationEventPublisher applicationEventPublisher;

    @InjectMocks
    private CustomerIssueServiceImpl customerIssueService;

    private UUID customerId;
    private UUID issueId;
    private UUID transactionId;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        issueId = UUID.randomUUID();
        transactionId = UUID.randomUUID();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    // ---------------------------------------------------------
    // TEST DATA HELPERS
    // ---------------------------------------------------------

    private CustomerIssueRequest createRequest() {

        CustomerIssueRequest request = new CustomerIssueRequest();

        request.setCustomerId(customerId);
        request.setTransactionId(transactionId);
        request.setCategory(IssueCategory.OTHER);
        request.setDescription("Unable to complete a transaction");

        return request;
    }

    private CustomerIssue createIssue(IssueStatus status) {

        CustomerIssue issue = new CustomerIssue();

        issue.setIssueId(issueId);
        issue.setCustomerId(customerId);
        issue.setTransactionId(transactionId);
        issue.setCategory(IssueCategory.OTHER);
        issue.setDescription("Unable to complete a transaction");
        issue.setStatus(status);

        return issue;
    }

    private void stubAuthenticatedCustomer() {

        when(customerAuthorizationService.getAuthenticatedCustomerId())
                .thenReturn(customerId);
    }

    private void authenticate(String role) {

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("operator-101")
                .claim("customerId", customerId.toString())
                .build();

        JwtAuthenticationToken authentication =
                new JwtAuthenticationToken(
                        jwt,
                        List.of(new SimpleGrantedAuthority(role))
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    private void authenticateOperator() {
        authenticate("ROLE_OPERATOR");
    }

    private void authenticateAdmin() {
        authenticate("ROLE_ADMIN");
    }

    private void authenticateAIService() {
        authenticate("ROLE_AI_SERVICE");
    }

    // ---------------------------------------------------------
    // CREATE ISSUE
    // ---------------------------------------------------------

    @Test
    void createIssue_shouldSaveAndReturnResponse() {

        stubAuthenticatedCustomer();

        CustomerIssueRequest request = createRequest();

        when(customerIssueRepository.save(any(CustomerIssue.class)))
                .thenAnswer(invocation -> {
                    CustomerIssue issue = invocation.getArgument(0);
                    issue.setIssueId(issueId);
                    return issue;
                });

        CustomerIssueResponse response =
                customerIssueService.createIssue(request);

        assertNotNull(response);
        assertEquals(issueId, response.getIssueId());
        assertEquals(customerId, response.getCustomerId());
        assertEquals(IssueCategory.OTHER, response.getCategory());
        assertEquals(IssueStatus.OPEN, response.getStatus());

        ArgumentCaptor<CustomerIssue> captor =
                ArgumentCaptor.forClass(CustomerIssue.class);

        verify(customerIssueRepository).save(captor.capture());

        assertEquals(customerId, captor.getValue().getCustomerId());
        assertEquals(IssueStatus.OPEN, captor.getValue().getStatus());

        verify(applicationEventPublisher, times(1))
        .publishEvent(any(CustomerIssueEvent.class));
    }

    @Test
    void createIssue_whenRequestIsNull_shouldThrowException() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.createIssue(null)
        );

        assertEquals(
                CustomerIssueConstants.INVALID_ISSUE_REQUEST_MESSAGE,
                exception.getMessage()
        );

        verifyNoInteractions(customerIssueRepository);
        verifyNoInteractions(customerAuthorizationService);
    }

    @Test
    void createIssue_whenDuplicateExists_shouldThrowException() {

        stubAuthenticatedCustomer();

        CustomerIssueRequest request = createRequest();

        when(customerIssueRepository
                .existsByCustomerIdAndTransactionIdAndCategoryAndStatusIn(
                        eq(customerId),
                        eq(transactionId),
                        eq(IssueCategory.OTHER),
                        anyCollection()
                )).thenReturn(true);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.createIssue(request)
        );

        assertEquals(
                "An active issue already exists for this transaction and category.",
                exception.getMessage()
        );

        verify(customerIssueRepository, never()).save(any());
    }

    @Test
    void createIssue_whenTransactionIdIsNull_shouldSkipDuplicateCheck() {

        stubAuthenticatedCustomer();

        CustomerIssueRequest request = createRequest();
        request.setTransactionId(null);

        when(customerIssueRepository.save(any(CustomerIssue.class)))
                .thenAnswer(invocation -> {
                    CustomerIssue issue = invocation.getArgument(0);
                    issue.setIssueId(issueId);
                    return issue;
                });

        CustomerIssueResponse response =
                customerIssueService.createIssue(request);

        assertNotNull(response);

        verify(customerIssueRepository, never())
                .existsByCustomerIdAndTransactionIdAndCategoryAndStatusIn(
                        any(), any(), any(), anyCollection()
                );
    }

    @Test
    void createEscalatedIssue_shouldSaveWithEscalatedStatus() {

        stubAuthenticatedCustomer();

        when(customerIssueRepository.save(any(CustomerIssue.class)))
                .thenAnswer(invocation -> {
                    CustomerIssue issue = invocation.getArgument(0);
                    issue.setIssueId(issueId);
                    return issue;
                });

        CustomerIssueResponse response =
                customerIssueService.createEscalatedIssue(createRequest());

        assertNotNull(response);
        assertEquals(IssueStatus.ESCALATED, response.getStatus());

        verify(applicationEventPublisher, times(1))
        .publishEvent(any(CustomerIssueEvent.class));
    }

    @Test
    void createIssue_whenEventPublishingFails_shouldStillReturnResponse() {

        stubAuthenticatedCustomer();

        when(customerIssueRepository.save(any(CustomerIssue.class)))
                .thenAnswer(invocation -> {
                    CustomerIssue issue = invocation.getArgument(0);
                    issue.setIssueId(issueId);
                    return issue;
                });

        doThrow(new RuntimeException("Event publisher unavailable"))
                .when(applicationEventPublisher)
                .publishEvent(any());

        CustomerIssueResponse response =
                customerIssueService.createIssue(createRequest());

        assertNotNull(response);
        assertEquals(issueId, response.getIssueId());
    }

    // ---------------------------------------------------------
    // GET ISSUE BY ID
    // ---------------------------------------------------------

    @Test
    void getIssueById_shouldReturnIssueWhenFound() {

        stubAuthenticatedCustomer();

        CustomerIssue issue = createIssue(IssueStatus.OPEN);

        when(customerIssueRepository.findByIssueIdAndCustomerId(
                issueId, customerId))
                .thenReturn(Optional.of(issue));

        CustomerIssueResponse response =
                customerIssueService.getIssueById(issueId);

        assertNotNull(response);
        assertEquals(issueId, response.getIssueId());
        assertEquals(customerId, response.getCustomerId());

        verify(customerIssueRepository)
                .findByIssueIdAndCustomerId(issueId, customerId);
    }

    @Test
    void getIssueById_whenIdIsNull_shouldThrowException() {

        stubAuthenticatedCustomer();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.getIssueById(null)
        );

        assertEquals(
                CustomerIssueConstants.INVALID_ISSUE_ID_MESSAGE,
                exception.getMessage()
        );

        verify(customerIssueRepository, never())
                .findByIssueIdAndCustomerId(any(), any());
    }

    @Test
    void getIssueById_whenIssueNotFound_shouldThrowException() {

        stubAuthenticatedCustomer();

        when(customerIssueRepository.findByIssueIdAndCustomerId(
                issueId, customerId))
                .thenReturn(Optional.empty());

        assertThrows(
                CustomerIssueNotFoundException.class,
                () -> customerIssueService.getIssueById(issueId)
        );
    }

    // ---------------------------------------------------------
    // GET ALL ISSUES
    // ---------------------------------------------------------

    @Test
    void getAllIssues_shouldReturnPaginatedResultsForOperator() {

        authenticateOperator();

        CustomerIssue issue = createIssue(IssueStatus.OPEN);

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("issueId")
                )
        );

        when(customerIssueRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(
                        List.of(issue), pageable, 1
                ));

        Page<CustomerIssueResponse> response =
                customerIssueService.getAllIssues(0, 10);

        assertNotNull(response);
        assertEquals(1, response.getTotalElements());
        assertEquals(issueId, response.getContent().get(0).getIssueId());

        verify(customerIssueRepository).findAll(pageable);
    }

    @Test
    void getAllIssues_shouldAllowAdmin() {

        authenticateAdmin();

        when(customerIssueRepository.findAll(any(Pageable.class)))
                .thenReturn(Page.empty());

        Page<CustomerIssueResponse> response =
                customerIssueService.getAllIssues(0, 10);

        assertNotNull(response);
        assertTrue(response.isEmpty());
    }

    @Test
    void getAllIssues_withoutAuthorization_shouldThrowAccessDenied() {

        authenticate("ROLE_CUSTOMER");

        assertThrows(
                AccessDeniedException.class,
                () -> customerIssueService.getAllIssues(0, 10)
        );

        verifyNoInteractions(customerIssueRepository);
    }

    @Test
    void getAllIssues_withoutAuthentication_shouldThrowAccessDenied() {

        SecurityContextHolder.clearContext();

        assertThrows(
                AccessDeniedException.class,
                () -> customerIssueService.getAllIssues(0, 10)
        );
    }

    @Test
    void getAllIssues_whenPageIsNegative_shouldThrowException() {

        authenticateOperator();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.getAllIssues(-1, 10)
        );

        assertEquals(
                CustomerIssueConstants.INVALID_PAGE_MESSAGE,
                exception.getMessage()
        );

        verifyNoInteractions(customerIssueRepository);
    }

    @Test
    void getAllIssues_whenPageSizeIsTooSmall_shouldThrowException() {

        authenticateOperator();

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.getAllIssues(0, 0)
        );

        verifyNoInteractions(customerIssueRepository);
    }

    @Test
    void getAllIssues_whenPageSizeIsTooLarge_shouldThrowException() {

        authenticateOperator();

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.getAllIssues(0, 101)
        );

        verifyNoInteractions(customerIssueRepository);
    }

    // ---------------------------------------------------------
    // GET ISSUES BY CUSTOMER ID
    // ---------------------------------------------------------

    @Test
    void getIssuesByCustomerId_shouldReturnPaginatedResults() {

        doNothing().when(customerAuthorizationService)
                .validateCustomerOwnership(customerId);

        CustomerIssue issue = createIssue(IssueStatus.OPEN);

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("issueId")
                )
        );

        when(customerIssueRepository.findByCustomerId(customerId, pageable))
                .thenReturn(new PageImpl<>(
                        List.of(issue), pageable, 1
                ));

        Page<CustomerIssueResponse> response =
                customerIssueService.getIssuesByCustomerId(
                        customerId, 0, 10
                );

        assertNotNull(response);
        assertEquals(1, response.getTotalElements());
        assertEquals(issueId, response.getContent().get(0).getIssueId());

        verify(customerAuthorizationService)
                .validateCustomerOwnership(customerId);
    }

    @Test
    void getIssuesByCustomerId_whenPageIsNegative_shouldThrowException() {

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.getIssuesByCustomerId(
                        customerId, -1, 10
                )
        );

        verifyNoInteractions(customerIssueRepository);
    }

    @Test
    void getIssuesByCustomerId_whenPageSizeIsInvalid_shouldThrowException() {

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.getIssuesByCustomerId(
                        customerId, 0, 101
                )
        );

        verifyNoInteractions(customerIssueRepository);
    }

    // ---------------------------------------------------------
    // UPDATE ISSUE STATUS
    // ---------------------------------------------------------

    @Test
    void updateIssueStatus_shouldAllowAIAnalyzing() {

        authenticateAIService();

        CustomerIssue issue = createIssue(IssueStatus.OPEN);

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.of(issue));

        when(customerIssueRepository.save(any(CustomerIssue.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerIssueResponse response =
                customerIssueService.updateIssueStatus(
                        issueId, IssueStatus.AI_ANALYZING
                );

        assertEquals(IssueStatus.AI_ANALYZING, response.getStatus());
    }

    @Test
    void updateIssueStatus_shouldAllowAIResponded() {

        authenticateAIService();

        CustomerIssue issue = createIssue(IssueStatus.AI_ANALYZING);

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.of(issue));

        when(customerIssueRepository.save(any(CustomerIssue.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerIssueResponse response =
                customerIssueService.updateIssueStatus(
                        issueId, IssueStatus.AI_RESPONDED
                );

        assertEquals(IssueStatus.AI_RESPONDED, response.getStatus());
    }

    @Test
    void updateIssueStatus_shouldAllowEscalation() {

        authenticateAIService();

        CustomerIssue issue = createIssue(IssueStatus.AI_ANALYZING);

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.of(issue));

        when(customerIssueRepository.save(any(CustomerIssue.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerIssueResponse response =
                customerIssueService.updateIssueStatus(
                        issueId, IssueStatus.ESCALATED
                );

        assertEquals(IssueStatus.ESCALATED, response.getStatus());

        verify(applicationEventPublisher, times(1))
        .publishEvent(any(CustomerIssueEvent.class));
    }

    @Test
    void updateIssueStatus_shouldAllowClosingResolvedIssue() {

        authenticateOperator();

        CustomerIssue issue = createIssue(IssueStatus.RESOLVED);

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.of(issue));

        when(customerIssueRepository.save(any(CustomerIssue.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerIssueResponse response =
                customerIssueService.updateIssueStatus(
                        issueId, IssueStatus.CLOSED
                );

        assertEquals(IssueStatus.CLOSED, response.getStatus());

        verify(applicationEventPublisher, times(1))
        .publishEvent(any(CustomerIssueEvent.class));
    }

    @Test
    void updateIssueStatus_whenIssueIdIsNull_shouldThrowException() {

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.updateIssueStatus(
                        null, IssueStatus.AI_ANALYZING
                )
        );
    }

    @Test
    void updateIssueStatus_whenNewStatusIsNull_shouldThrowException() {

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.updateIssueStatus(
                        issueId, null
                )
        );
    }

    @Test
    void updateIssueStatus_whenBothArgumentsAreNull_shouldThrowException() {

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.updateIssueStatus(null, null)
        );
    }

    @Test
    void updateIssueStatus_whenTransitionIsInvalid_shouldThrowException() {

        authenticateAIService();

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.of(createIssue(IssueStatus.OPEN)));

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.updateIssueStatus(
                        issueId, IssueStatus.AI_RESPONDED
                )
        );

        verify(customerIssueRepository, never()).save(any());
    }

    @Test
    void updateIssueStatus_whenSameStatusIsRequested_shouldThrowException() {

        authenticateAIService();

        assertThrows(
                AccessDeniedException.class,
                () -> customerIssueService.updateIssueStatus(
                        issueId,
                        IssueStatus.OPEN
                )
        );

        verify(customerIssueRepository, never()).findById(any());
    }

    @Test
    void updateIssueStatus_whenResolvedBeforeHumanResolution_shouldThrowException() {

        authenticateOperator();

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.of(createIssue(IssueStatus.AI_RESPONDED)));

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.updateIssueStatus(
                        issueId, IssueStatus.RESOLVED
                )
        );
    }

    @Test
    void updateIssueStatus_whenUnauthorized_shouldThrowAccessDenied() {

        authenticate("ROLE_CUSTOMER");

        assertThrows(
                AccessDeniedException.class,
                () -> customerIssueService.updateIssueStatus(
                        issueId, IssueStatus.AI_ANALYZING
                )
        );

        verify(customerIssueRepository, never()).findById(any());
    }

    @Test
    void updateIssueStatus_whenIssueDoesNotExist_shouldThrowNotFound() {

        authenticateAIService();

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.empty());

        assertThrows(
                CustomerIssueNotFoundException.class,
                () -> customerIssueService.updateIssueStatus(
                        issueId, IssueStatus.AI_ANALYZING
                )
        );
    }

    // ---------------------------------------------------------
    // ASSIGN ISSUE TO OPERATOR
    // ---------------------------------------------------------

    @Test
    void assignIssueToOperator_shouldAssignEscalatedIssue() {

        authenticateOperator();

        CustomerIssue issue = createIssue(IssueStatus.ESCALATED);

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.of(issue));

        when(customerIssueRepository.save(any(CustomerIssue.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerIssueResponse response =
                customerIssueService.assignIssueToOperator(issueId);

        assertEquals(IssueStatus.HUMAN_ASSIGNED, response.getStatus());
        assertEquals("operator-101", response.getAssignedOperator());

        verify(applicationEventPublisher, times(1))
        .publishEvent(any(CustomerIssueEvent.class));
    }

    @Test
    void assignIssueToOperator_shouldAssignOpenIssue() {

        authenticateOperator();

        CustomerIssue issue = createIssue(IssueStatus.OPEN);

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.of(issue));

        when(customerIssueRepository.save(any(CustomerIssue.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerIssueResponse response =
                customerIssueService.assignIssueToOperator(issueId);

        assertEquals(IssueStatus.HUMAN_ASSIGNED, response.getStatus());
    }

    @Test
    void assignIssueToOperator_whenIssueIdIsNull_shouldThrowException() {

        authenticateOperator();

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.assignIssueToOperator(null)
        );
    }

    @Test
    void assignIssueToOperator_whenStatusIsInvalid_shouldThrowException() {

        authenticateOperator();

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.of(createIssue(IssueStatus.RESOLVED)));

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.assignIssueToOperator(issueId)
        );

        verify(customerIssueRepository, never()).save(any());
    }

    @Test
    void assignIssueToOperator_withoutAuthentication_shouldThrowAccessDenied() {

        SecurityContextHolder.clearContext();

        assertThrows(
                AccessDeniedException.class,
                () -> customerIssueService.assignIssueToOperator(issueId)
        );

        verifyNoInteractions(customerIssueRepository);
    }

    @Test
    void assignIssueToOperator_withoutOperatorRole_shouldThrowAccessDenied() {

        authenticate("ROLE_CUSTOMER");

        assertThrows(
                AccessDeniedException.class,
                () -> customerIssueService.assignIssueToOperator(issueId)
        );

        verifyNoInteractions(customerIssueRepository);
    }

    // ---------------------------------------------------------
    // RESOLVE ISSUE
    // ---------------------------------------------------------

    @Test
    void resolveIssue_shouldAllowAIResolution() {

        authenticateAIService();

        CustomerIssue issue = createIssue(IssueStatus.AI_RESPONDED);

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.of(issue));

        when(customerIssueRepository.save(any(CustomerIssue.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerIssueResponse response =
                customerIssueService.resolveIssue(
                        issueId,
                        ResolutionType.AI_RESOLVED,
                        "Resolved by AI"
                );

        assertEquals(IssueStatus.RESOLVED, response.getStatus());
        assertEquals(ResolutionType.AI_RESOLVED, response.getResolutionType());
        assertEquals("Resolved by AI", response.getResolutionNotes());

        verify(applicationEventPublisher, times(1))
        .publishEvent(any(CustomerIssueEvent.class));
    }

    @Test
    void resolveIssue_shouldAllowHumanResolution() {

        authenticateOperator();

        CustomerIssue issue = createIssue(IssueStatus.HUMAN_ASSIGNED);

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.of(issue));

        when(customerIssueRepository.save(any(CustomerIssue.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerIssueResponse response =
                customerIssueService.resolveIssue(
                        issueId,
                        ResolutionType.HUMAN_RESOLVED,
                        "Resolved by operator"
                );

        assertEquals(IssueStatus.HUMAN_RESOLVED, response.getStatus());
        assertEquals(
                ResolutionType.HUMAN_RESOLVED,
                response.getResolutionType()
        );
    }

    @Test
    void resolveIssue_whenUnresolved_shouldEscalateIssue() {

        authenticateOperator();

        CustomerIssue issue = createIssue(IssueStatus.HUMAN_ASSIGNED);

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.of(issue));

        when(customerIssueRepository.save(any(CustomerIssue.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerIssueResponse response =
                customerIssueService.resolveIssue(
                        issueId,
                        ResolutionType.UNRESOLVED,
                        "Further investigation required"
                );

        assertEquals(IssueStatus.ESCALATED, response.getStatus());
        assertEquals(ResolutionType.UNRESOLVED, response.getResolutionType());

        verify(applicationEventPublisher, times(1))
        .publishEvent(any(CustomerIssueEvent.class));
    }

    @Test
    void resolveIssue_whenIssueIdIsNull_shouldThrowException() {

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.resolveIssue(
                        null, ResolutionType.AI_RESOLVED, "Notes"
                )
        );
    }

    @Test
    void resolveIssue_whenResolutionTypeIsNull_shouldThrowException() {

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.resolveIssue(
                        issueId, null, "Notes"
                )
        );
    }

    @Test
    void resolveIssue_whenAIStatusIsInvalid_shouldThrowException() {

        authenticateAIService();

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.of(createIssue(IssueStatus.OPEN)));

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.resolveIssue(
                        issueId, ResolutionType.AI_RESOLVED, "Notes"
                )
        );

        verify(customerIssueRepository, never()).save(any());
    }

    @Test
    void resolveIssue_whenHumanStatusIsInvalid_shouldThrowException() {

        authenticateOperator();

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.of(createIssue(IssueStatus.OPEN)));

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.resolveIssue(
                        issueId, ResolutionType.HUMAN_RESOLVED, "Notes"
                )
        );
    }

    @Test
    void resolveIssue_whenUnresolvedStatusIsInvalid_shouldThrowException() {

        authenticateOperator();

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.of(createIssue(IssueStatus.OPEN)));

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueService.resolveIssue(
                        issueId, ResolutionType.UNRESOLVED, "Notes"
                )
        );
    }

    @Test
    void resolveIssue_whenUnauthorized_shouldThrowAccessDenied() {

        authenticate("ROLE_CUSTOMER");

        assertThrows(
                AccessDeniedException.class,
                () -> customerIssueService.resolveIssue(
                        issueId,
                        ResolutionType.HUMAN_RESOLVED,
                        "Notes"
                )
        );

        verify(customerIssueRepository, never()).findById(any());
    }

    @Test
    void resolveIssue_whenIssueDoesNotExist_shouldThrowNotFound() {

        authenticateAIService();

        when(customerIssueRepository.findById(issueId))
                .thenReturn(Optional.empty());

        assertThrows(
                CustomerIssueNotFoundException.class,
                () -> customerIssueService.resolveIssue(
                        issueId,
                        ResolutionType.AI_RESOLVED,
                        "Notes"
                )
        );
    }
}
