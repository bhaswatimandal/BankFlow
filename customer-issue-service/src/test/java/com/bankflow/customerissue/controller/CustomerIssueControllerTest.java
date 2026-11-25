
package com.bankflow.customerissue.controller;

import com.bankflow.customerissue.dto.CustomerIssueRequest;
import com.bankflow.customerissue.dto.CustomerIssueResponse;
import com.bankflow.customerissue.enums.IssueCategory;
import com.bankflow.customerissue.enums.IssuePriority;
import com.bankflow.customerissue.enums.IssueStatus;
import com.bankflow.customerissue.enums.ResolutionType;
import com.bankflow.customerissue.exception.CustomerIssueNotFoundException;
import com.bankflow.customerissue.exception.GlobalExceptionHandler;
import com.bankflow.customerissue.service.CustomerIssueService;

import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CustomerIssueControllerTest {

    private static final String BASE_URL =
            "/api/v1/customer-issues";

    private MockMvc mockMvc;

    private CustomerIssueService customerIssueService;

    private ObjectMapper objectMapper;

    private UUID customerId;

    private UUID issueId;


    @BeforeEach
    void setUp() {

        customerIssueService =
                mock(CustomerIssueService.class);

        CustomerIssueController controller =
                new CustomerIssueController(
                        customerIssueService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(
                        new GlobalExceptionHandler())
                .build();

        objectMapper = new ObjectMapper();

        customerId = UUID.randomUUID();

        issueId = UUID.randomUUID();
    }


    // ---------------------------------------------------------
    // CREATE ISSUE
    // ---------------------------------------------------------

    @Test
    void createIssueShouldReturn201() throws Exception {

        CustomerIssueRequest request =
                createRequest();

        CustomerIssueResponse response =
                createResponse();

        when(customerIssueService.createIssue(
                any(CustomerIssueRequest.class)))
                .thenReturn(response);

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.issueId")
                        .value(issueId.toString()))
                .andExpect(jsonPath("$.customerId")
                        .value(customerId.toString()))
                .andExpect(jsonPath("$.status")
                        .value(IssueStatus.OPEN.name()));

        verify(customerIssueService)
                .createIssue(any(CustomerIssueRequest.class));
    }


    @Test
    void createIssueShouldReturn400WhenCustomerIdIsMissing()
            throws Exception {

        String invalidRequest = """
                {
                    "category": "OTHER",
                    "description": "Unable to complete a transaction"
                }
                """;

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(customerIssueService);
    }


    @Test
    void createIssueShouldReturn400WhenCategoryIsMissing()
            throws Exception {

        String invalidRequest = """
                {
                    "customerId": "%s",
                    "description": "Unable to complete a transaction"
                }
                """.formatted(customerId);

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(customerIssueService);
    }


    @Test
    void createIssueShouldReturn400WhenDescriptionIsBlank()
            throws Exception {

        CustomerIssueRequest request =
                createRequest();

        request.setDescription("   ");

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(customerIssueService);
    }


    @Test
    void createIssueShouldReturn400WhenDescriptionExceedsMaximumLength()
            throws Exception {

        CustomerIssueRequest request =
                createRequest();

        request.setDescription("A".repeat(2001));

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(customerIssueService);
    }


    @Test
    void createIssueShouldReturn400WhenCategoryIsInvalid()
            throws Exception {

        String invalidRequest = """
                {
                    "customerId": "%s",
                    "category": "INVALID_CATEGORY",
                    "description": "Unable to complete a transaction"
                }
                """.formatted(customerId);

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(customerIssueService);
    }


    @Test
    void createIssueShouldReturn400WhenRequestBodyIsInvalid()
            throws Exception {

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{invalid-json"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(customerIssueService);
    }


    @Test
    void createIssueShouldReturn500WhenServiceThrowsUnexpectedException()
            throws Exception {

        CustomerIssueRequest request =
                createRequest();

        when(customerIssueService.createIssue(
                any(CustomerIssueRequest.class)))
                .thenThrow(new RuntimeException(
                        "Unexpected database error"));

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request)))
                .andExpect(status().isInternalServerError());

        verify(customerIssueService)
                .createIssue(any(CustomerIssueRequest.class));
    }


    // ---------------------------------------------------------
    // GET ISSUE BY ID
    // ---------------------------------------------------------

    @Test
    void getIssueByIdShouldReturn200() throws Exception {

        CustomerIssueResponse response =
                createResponse();

        when(customerIssueService.getIssueById(issueId))
                .thenReturn(response);

        mockMvc.perform(
                        get(BASE_URL + "/{issueId}", issueId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.issueId")
                        .value(issueId.toString()))
                .andExpect(jsonPath("$.customerId")
                        .value(customerId.toString()));

        verify(customerIssueService)
                .getIssueById(issueId);
    }


    @Test
    void getIssueByIdShouldReturn404WhenNotFound()
            throws Exception {

        when(customerIssueService.getIssueById(issueId))
                .thenThrow(
                        new CustomerIssueNotFoundException(
                                issueId.toString()));

        mockMvc.perform(
                        get(BASE_URL + "/{issueId}", issueId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        verify(customerIssueService)
                .getIssueById(issueId);
    }


    @Test
    void getIssueByIdShouldReturn400ForInvalidUuid()
            throws Exception {

        mockMvc.perform(
                        get(BASE_URL + "/{issueId}", "invalid-uuid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(customerIssueService);
    }


    // ---------------------------------------------------------
    // GET ALL ISSUES
    // ---------------------------------------------------------

    @Test
    void getAllIssuesShouldReturn200() throws Exception {

        Page<CustomerIssueResponse> page =
                new PageImpl<>(
                        List.of(createResponse()),
                        PageRequest.of(0, 10),
                        1);

        when(customerIssueService.getAllIssues(0, 10))
                .thenReturn(page);

        mockMvc.perform(
                        get(BASE_URL)
                                .param("page", "0")
                                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()")
                        .value(1));

        verify(customerIssueService)
                .getAllIssues(0, 10);
    }


    @Test
    void getAllIssuesShouldUseDefaultPagination()
            throws Exception {

        when(customerIssueService.getAllIssues(0, 10))
                .thenReturn(
                        Page.empty(PageRequest.of(0, 10)));

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());

        verify(customerIssueService)
                .getAllIssues(0, 10);
    }


    // ---------------------------------------------------------
    // GET ISSUES BY CUSTOMER ID
    // ---------------------------------------------------------

    @Test
    void getIssuesByCustomerIdShouldReturn200()
            throws Exception {

        Page<CustomerIssueResponse> page =
                new PageImpl<>(
                        List.of(createResponse()),
                        PageRequest.of(0, 10),
                        1);

        when(customerIssueService.getIssuesByCustomerId(
                customerId, 0, 10))
                .thenReturn(page);

        mockMvc.perform(
                        get(BASE_URL)
                                .param("customerId",
                                        customerId.toString())
                                .param("page", "0")
                                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()")
                        .value(1));

        verify(customerIssueService)
                .getIssuesByCustomerId(
                        customerId, 0, 10);
    }


    @Test
    void getIssuesByCustomerIdShouldReturn400ForInvalidUuid()
            throws Exception {

        mockMvc.perform(
                        get(BASE_URL)
                                .param("customerId", "invalid-uuid")
                                .param("page", "0")
                                .param("size", "10"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(customerIssueService);
    }


    @Test
    void getIssuesByCustomerIdShouldUseDefaultPagination()
            throws Exception {

        when(customerIssueService.getIssuesByCustomerId(
                customerId, 0, 10))
                .thenReturn(
                        Page.empty(PageRequest.of(0, 10)));

        mockMvc.perform(
                        get(BASE_URL)
                                .param("customerId",
                                        customerId.toString()))
                .andExpect(status().isOk());

        verify(customerIssueService)
                .getIssuesByCustomerId(
                        customerId, 0, 10);
    }


    // ---------------------------------------------------------
    // UPDATE ISSUE STATUS
    // ---------------------------------------------------------

    @Test
    void updateIssueStatusShouldReturn200()
            throws Exception {

        CustomerIssueResponse response =
                createResponse();

        response.setStatus(IssueStatus.ESCALATED);

        when(customerIssueService.updateIssueStatus(
                issueId,
                IssueStatus.ESCALATED))
                .thenReturn(response);

        mockMvc.perform(
                        patch(BASE_URL + "/{issueId}/status", issueId)
                                .param("status",
                                        IssueStatus.ESCALATED.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.issueId")
                        .value(issueId.toString()))
                .andExpect(jsonPath("$.status")
                        .value(IssueStatus.ESCALATED.name()));

        verify(customerIssueService)
                .updateIssueStatus(
                        issueId,
                        IssueStatus.ESCALATED);
    }


    @Test
    void updateIssueStatusShouldReturn400ForInvalidStatus()
            throws Exception {

        mockMvc.perform(
                        patch(BASE_URL + "/{issueId}/status", issueId)
                                .param("status", "INVALID_STATUS"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(customerIssueService);
    }


    @Test
    void updateIssueStatusShouldReturn400WhenStatusIsMissing()
            throws Exception {

        mockMvc.perform(
                        patch(BASE_URL + "/{issueId}/status", issueId))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(customerIssueService);
    }


    // ---------------------------------------------------------
    // ASSIGN ISSUE TO OPERATOR
    // ---------------------------------------------------------

    @Test
    void assignIssueToOperatorShouldReturn200()
            throws Exception {

        CustomerIssueResponse response =
                createResponse();

        response.setStatus(IssueStatus.HUMAN_ASSIGNED);

        when(customerIssueService.assignIssueToOperator(issueId))
                .thenReturn(response);

        mockMvc.perform(
                        patch(BASE_URL + "/{issueId}/assign", issueId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.issueId")
                        .value(issueId.toString()))
                .andExpect(jsonPath("$.status")
                        .value(IssueStatus.HUMAN_ASSIGNED.name()));

        verify(customerIssueService)
                .assignIssueToOperator(issueId);
    }


    @Test
    void assignIssueToOperatorShouldReturn404WhenIssueNotFound()
            throws Exception {

        when(customerIssueService.assignIssueToOperator(issueId))
                .thenThrow(
                        new CustomerIssueNotFoundException(
                                issueId.toString()));

        mockMvc.perform(
                        patch(BASE_URL + "/{issueId}/assign", issueId))
                .andExpect(status().isNotFound());

        verify(customerIssueService)
                .assignIssueToOperator(issueId);
    }


    // ---------------------------------------------------------
    // RESOLVE ISSUE
    // ---------------------------------------------------------

    @Test
    void resolveIssueShouldReturn200()
            throws Exception {

        CustomerIssueResponse response =
                createResponse();

        response.setStatus(IssueStatus.HUMAN_RESOLVED);

        when(customerIssueService.resolveIssue(
                issueId,
                ResolutionType.HUMAN_RESOLVED,
                "Issue resolved by operator"))
                .thenReturn(response);

        mockMvc.perform(
                        patch(BASE_URL + "/{issueId}/resolve", issueId)
                                .param(
                                        "resolutionType",
                                        ResolutionType.HUMAN_RESOLVED.name())
                                .param(
                                        "resolutionNotes",
                                        "Issue resolved by operator"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.issueId")
                        .value(issueId.toString()))
                .andExpect(jsonPath("$.status")
                        .value(IssueStatus.HUMAN_RESOLVED.name()));

        verify(customerIssueService)
                .resolveIssue(
                        issueId,
                        ResolutionType.HUMAN_RESOLVED,
                        "Issue resolved by operator");
    }


    @Test
    void resolveIssueShouldAllowMissingResolutionNotes()
            throws Exception {

        CustomerIssueResponse response =
                createResponse();

        response.setStatus(IssueStatus.HUMAN_RESOLVED);

        when(customerIssueService.resolveIssue(
                issueId,
                ResolutionType.HUMAN_RESOLVED,
                null))
                .thenReturn(response);

        mockMvc.perform(
                        patch(BASE_URL + "/{issueId}/resolve", issueId)
                                .param(
                                        "resolutionType",
                                        ResolutionType.HUMAN_RESOLVED.name()))
                .andExpect(status().isOk());

        verify(customerIssueService)
                .resolveIssue(
                        issueId,
                        ResolutionType.HUMAN_RESOLVED,
                        null);
    }


    @Test
    void resolveIssueShouldReturn400ForInvalidResolutionType()
            throws Exception {

        mockMvc.perform(
                        patch(BASE_URL + "/{issueId}/resolve", issueId)
                                .param("resolutionType",
                                        "INVALID_RESOLUTION"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(customerIssueService);
    }


    @Test
    void resolveIssueShouldReturn400WhenResolutionTypeIsMissing()
            throws Exception {

        mockMvc.perform(
                        patch(BASE_URL + "/{issueId}/resolve", issueId))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(customerIssueService);
    }


    // ---------------------------------------------------------
    // COMMON TEST DATA
    // ---------------------------------------------------------

    private CustomerIssueRequest createRequest() {

        CustomerIssueRequest request =
                new CustomerIssueRequest();

        request.setCustomerId(customerId);

        request.setCategory(IssueCategory.OTHER);

        request.setDescription(
                "Unable to complete a transaction");

        return request;
    }


    private CustomerIssueResponse createResponse() {

        CustomerIssueResponse response =
                new CustomerIssueResponse();

        response.setIssueId(issueId);

        response.setCustomerId(customerId);

        response.setCategory(IssueCategory.OTHER);

        response.setStatus(IssueStatus.OPEN);

        response.setPriority(IssuePriority.MEDIUM);

        return response;
    }
}
