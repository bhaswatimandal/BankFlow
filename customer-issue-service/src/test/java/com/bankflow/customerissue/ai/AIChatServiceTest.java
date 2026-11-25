
package com.bankflow.customerissue.ai;

import com.bankflow.customerissue.client.AccountServiceClient.AccountLookupResponse;
import com.bankflow.customerissue.dto.CustomerIssueResponse;
import com.bankflow.customerissue.dto.FraudEvaluationResponse;
import com.bankflow.customerissue.dto.TransactionLookupResponse;
import com.bankflow.customerissue.enums.IssueCategory;
import com.bankflow.customerissue.exception.AIServiceException;
import com.bankflow.customerissue.security.AIResponseGuardrailService;
import com.bankflow.customerissue.security.PiiMaskingService;
import com.bankflow.customerissue.service.CustomerIssueCreationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AIChatServiceTest {

    private ChatClient chatClient;
    private ChatClient.Builder chatClientBuilder;
    private ChatClient.ChatClientRequestSpec requestSpec;
    private ChatClient.CallResponseSpec responseSpec;

    private EscalationDecisionService escalationDecisionService;
    private TransactionQueryService transactionQueryService;
    private AccountQueryService accountQueryService;
    private FraudQueryService fraudQueryService;
    private PiiMaskingService piiMaskingService;
    private AIResponseGuardrailService aiResponseGuardrailService;
    private CustomerIssueCreationService customerIssueCreationService;

    private AIChatService aiChatService;

    private final UUID customerId = UUID.randomUUID();

    @BeforeEach
    void setUp() {

        chatClientBuilder = mock(ChatClient.Builder.class);
        chatClient = mock(ChatClient.class);
        requestSpec = mock(ChatClient.ChatClientRequestSpec.class);
        responseSpec = mock(ChatClient.CallResponseSpec.class);

        escalationDecisionService = mock(EscalationDecisionService.class);
        transactionQueryService = mock(TransactionQueryService.class);
        accountQueryService = mock(AccountQueryService.class);
        fraudQueryService = mock(FraudQueryService.class);
        piiMaskingService = new PiiMaskingService();
        aiResponseGuardrailService = mock(AIResponseGuardrailService.class);
        customerIssueCreationService = mock(CustomerIssueCreationService.class);

        when(chatClientBuilder.build()).thenReturn(chatClient);
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.system(anyString())).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(responseSpec);

        when(responseSpec.content())
                .thenReturn("Here is the information you requested.");

        when(aiResponseGuardrailService.validateAndSanitize(anyString()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(escalationDecisionService.evaluate(anyString()))
                .thenReturn(EscalationDecision.NOT_REQUIRED);

        when(transactionQueryService.isTransactionStatusQuery(anyString()))
                .thenReturn(false);

        when(transactionQueryService.getRecentAuthorizedTransactions(
                any(UUID.class), anyInt()))
                .thenReturn(List.of());

        when(fraudQueryService.isFraudQuery(anyString()))
                .thenReturn(false);

        when(accountQueryService.isBalanceQuery(anyString()))
                .thenReturn(false);

        aiChatService = new AIChatService(
                chatClientBuilder,
                escalationDecisionService,
                transactionQueryService,
                accountQueryService,
                fraudQueryService,
                piiMaskingService,
                aiResponseGuardrailService,
                customerIssueCreationService
        );
    }

    /*
     * Captures the system prompt passed to Spring AI.
     * This avoids Mockito matcher ambiguity with system(String).
     */
    private String captureSystemPrompt() {

        ArgumentCaptor<String> promptCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(requestSpec).system(promptCaptor.capture());

        return promptCaptor.getValue();
    }

    private void assertSystemPromptContains(String... expectedValues) {

        String systemPrompt = captureSystemPrompt();

        for (String expectedValue : expectedValues) {
            assertTrue(
                    systemPrompt.contains(expectedValue),
                    "System prompt should contain: " + expectedValue
            );
        }
    }

    private void verifyEscalatedCategory(
            String message,
            IssueCategory expectedCategory) {

        UUID issueId = UUID.randomUUID();

        CustomerIssueResponse createdIssue = new CustomerIssueResponse();
        createdIssue.setIssueId(issueId);

        when(escalationDecisionService.evaluate(message))
                .thenReturn(EscalationDecision.REQUIRED);

        when(customerIssueCreationService.createEscalatedIssue(
                eq(customerId),
                isNull(),
                eq(expectedCategory),
                anyString()
        )).thenReturn(createdIssue);

        aiChatService.generateResponse(message, customerId);

        verify(customerIssueCreationService).createEscalatedIssue(
                eq(customerId),
                isNull(),
                eq(expectedCategory),
                anyString()
        );
    }

    // ---------------------------------------------------------
    // INPUT VALIDATION
    // ---------------------------------------------------------

    @Test
    void generateResponse_whenMessageIsNull_shouldThrowException() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> aiChatService.generateResponse(null, customerId)
        );

        assertEquals("Message cannot be empty", exception.getMessage());

        verifyNoInteractions(chatClient);
    }

    @Test
    void generateResponse_whenMessageIsBlank_shouldThrowException() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> aiChatService.generateResponse("   ", customerId)
        );

        assertEquals("Message cannot be empty", exception.getMessage());

        verifyNoInteractions(chatClient);
    }

    @Test
    void generateResponse_whenCustomerIdIsNull_shouldThrowException() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> aiChatService.generateResponse("Hello", null)
        );

        assertEquals(
                "Authenticated customer identity is required",
                exception.getMessage()
        );

        verifyNoInteractions(chatClient);
    }

    // ---------------------------------------------------------
    // GENERAL AI RESPONSE
    // ---------------------------------------------------------

    @Test
    void generateResponse_whenValidGeneralQuery_shouldReturnAIResponse() {

        String message = "How can I contact customer support?";

        String result = aiChatService.generateResponse(message, customerId);

        assertEquals("Here is the information you requested.", result);

        verify(escalationDecisionService).evaluate(message);

        verify(aiResponseGuardrailService)
                .validateAndSanitize("Here is the information you requested.");

        assertSystemPromptContains(
                "BankFlow's AI Customer Assistant",
                "general support question"
        );

        verify(requestSpec).user(message);
    }

    @Test
    void generateResponse_shouldApplyResponseGuardrail() {

        when(responseSpec.content()).thenReturn("Raw AI response");

        when(aiResponseGuardrailService.validateAndSanitize("Raw AI response"))
                .thenReturn("Sanitized AI response");

        String result = aiChatService.generateResponse(
                "How can I contact support?", customerId);

        assertEquals("Sanitized AI response", result);
    }

    // ---------------------------------------------------------
    // ESCALATION
    // ---------------------------------------------------------

    @Test
    void generateResponse_whenEscalationRequired_shouldCreateIssue() {

        String message = "Someone used my card without my permission";

        UUID issueId = UUID.randomUUID();

        CustomerIssueResponse createdIssue = new CustomerIssueResponse();
        createdIssue.setIssueId(issueId);

        when(escalationDecisionService.evaluate(message))
                .thenReturn(EscalationDecision.REQUIRED);

        when(customerIssueCreationService.createEscalatedIssue(
                eq(customerId),
                isNull(),
                eq(IssueCategory.SUSPECTED_FRAUD),
                anyString()
        )).thenReturn(createdIssue);

        String result = aiChatService.generateResponse(message, customerId);

        assertTrue(result.contains(
                "Your support issue has been successfully recorded."));

        assertTrue(result.contains(issueId.toString()));

        verify(customerIssueCreationService).createEscalatedIssue(
                eq(customerId),
                isNull(),
                eq(IssueCategory.SUSPECTED_FRAUD),
                anyString()
        );

        assertSystemPromptContains("human support escalation");
    }

    @Test
    void generateResponse_whenEscalationNotRequired_shouldNotCreateIssue() {

        aiChatService.generateResponse(
                "How can I check my account details?", customerId);

        verify(customerIssueCreationService, never())
                .createEscalatedIssue(any(), any(), any(), anyString());
    }

    @Test
    void generateResponse_whenIssueCreationFails_shouldThrowAIServiceException() {

        String message = "Someone used my card without my permission";

        when(escalationDecisionService.evaluate(message))
                .thenReturn(EscalationDecision.REQUIRED);

        when(customerIssueCreationService.createEscalatedIssue(
                any(), any(), any(), anyString()))
                .thenThrow(new RuntimeException("Issue creation failed"));

        AIServiceException exception = assertThrows(
                AIServiceException.class,
                () -> aiChatService.generateResponse(message, customerId)
        );

        assertEquals(
                "Unable to generate an AI response at this time",
                exception.getMessage()
        );

        assertInstanceOf(RuntimeException.class, exception.getCause());

        verifyNoInteractions(chatClient);
    }

    // ---------------------------------------------------------
    // ISSUE CATEGORY DETECTION
    // ---------------------------------------------------------

    @Test
    void generateResponse_whenTransactionFailed_shouldUseCorrectCategory() {

        verifyEscalatedCategory(
                "My transaction failed",
                IssueCategory.TRANSACTION_FAILED
        );
    }

    @Test
    void generateResponse_whenTransactionPending_shouldUseCorrectCategory() {

    	verifyEscalatedCategory(
    	        "My transaction pending",
    	        IssueCategory.TRANSACTION_PENDING
    	);
    }

    @Test
    void generateResponse_whenMoneyNotReceived_shouldUseCorrectCategory() {

        verifyEscalatedCategory(
                "Money not received by the receiver",
                IssueCategory.TRANSACTION_NOT_RECEIVED
        );
    }

    @Test
    void generateResponse_whenFraudBlock_shouldUseCorrectCategory() {

        verifyEscalatedCategory(
                "My transaction was blocked due to fraud",
                IssueCategory.FRAUD_BLOCK
        );
    }

    @Test
    void generateResponse_whenBalanceDiscrepancy_shouldUseCorrectCategory() {

        verifyEscalatedCategory(
                "There is a balance mismatch in my account",
                IssueCategory.BALANCE_DISCREPANCY
        );
    }

    @Test
    void generateResponse_whenAccountIssue_shouldUseCorrectCategory() {

    	verifyEscalatedCategory(
    	        "My account blocked",
    	        IssueCategory.ACCOUNT_ISSUE
    	);
    }

    @Test
    void generateResponse_whenNotificationIssue_shouldUseCorrectCategory() {

        verifyEscalatedCategory(
                "I am not receiving SMS alerts",
                IssueCategory.NOTIFICATION_ISSUE
        );
    }

    @Test
    void generateResponse_whenNoKnownCategoryMatches_shouldUseOtherCategory() {

        verifyEscalatedCategory(
                "I need help with another banking issue",
                IssueCategory.OTHER
        );
    }

    // ---------------------------------------------------------
    // PII MASKING
    // ---------------------------------------------------------

    @Test
    void generateResponse_shouldMaskSensitiveCustomerMessageBeforeSendingToAI() {

        String message = "Please contact me at testuser@example.com";

        aiChatService.generateResponse(message, customerId);

        verify(requestSpec).user(
                "Please contact me at [MASKED]"
        );
    }

    @Test
    void generateResponse_whenEscalating_shouldPersistMaskedDescription() {

        String message =
                "My email is testuser@example.com and someone used my card";

        UUID issueId = UUID.randomUUID();

        CustomerIssueResponse createdIssue = new CustomerIssueResponse();
        createdIssue.setIssueId(issueId);

        when(escalationDecisionService.evaluate(message))
                .thenReturn(EscalationDecision.REQUIRED);

        when(customerIssueCreationService.createEscalatedIssue(
                any(), any(), any(), anyString()))
                .thenReturn(createdIssue);

        aiChatService.generateResponse(message, customerId);

        verify(customerIssueCreationService).createEscalatedIssue(
                eq(customerId),
                isNull(),
                eq(IssueCategory.SUSPECTED_FRAUD),
                eq("My email is [MASKED] and someone used my card")
        );
    }

    // ---------------------------------------------------------
    // TRANSACTION LOOKUP
    // ---------------------------------------------------------

    @Test
    void generateResponse_whenTransactionQueryHasNoRecords_shouldNotInventContext() {

        String message = "Show my transaction status";

        when(transactionQueryService.isTransactionStatusQuery(message))
                .thenReturn(true);

        when(transactionQueryService.getRecentAuthorizedTransactions(
                customerId, 5))
                .thenReturn(List.of());

        aiChatService.generateResponse(message, customerId);

        verify(transactionQueryService)
                .getRecentAuthorizedTransactions(customerId, 5);

        assertSystemPromptContains(
                "No relevant transaction records were found"
        );
    }

    @Test
    void generateResponse_whenTransactionRecordsExist_shouldIncludeContext() {

        String message = "Show my transaction status";

        UUID transactionId = UUID.randomUUID();

        TransactionLookupResponse transaction =
                new TransactionLookupResponse();

        transaction.setTransactionId(transactionId);
        transaction.setStatus("SUCCESS");
        transaction.setType("TRANSFER");
        transaction.setAmount(new BigDecimal("2500.00"));
        transaction.setCurrency("INR");
        transaction.setCreatedAt(
                Instant.parse("2026-01-10T10:00:00Z"));

        when(transactionQueryService.isTransactionStatusQuery(message))
                .thenReturn(true);

        when(transactionQueryService.getRecentAuthorizedTransactions(
                customerId, 5))
                .thenReturn(List.of(transaction));

        aiChatService.generateResponse(message, customerId);

        assertSystemPromptContains(
                transactionId.toString(),
                "2500.00",
                "SUCCESS",
                "INR"
        );
    }

    // ---------------------------------------------------------
    // FRAUD LOOKUP
    // ---------------------------------------------------------

    @Test
    void generateResponse_whenFraudQueryHasNoTransactions_shouldNotFetchEvaluation() {

        String message = "Is there any fraud in my account?";

        when(fraudQueryService.isFraudQuery(message))
                .thenReturn(true);

        when(transactionQueryService.getRecentAuthorizedTransactions(
                customerId, 5))
                .thenReturn(List.of());

        aiChatService.generateResponse(message, customerId);

        verify(fraudQueryService, never()).getEvaluation(any());

        assertSystemPromptContains(
                "No authorized transaction records were found"
        );
    }

    @Test
    void generateResponse_whenFraudEvaluationExists_shouldIncludeEvaluationDetails() {

        String message = "Check suspicious fraud activity";

        UUID transactionId = UUID.randomUUID();

        TransactionLookupResponse transaction =
                new TransactionLookupResponse();

        transaction.setTransactionId(transactionId);
        transaction.setStatus("SUCCESS");
        transaction.setType("TRANSFER");
        transaction.setAmount(new BigDecimal("1000.00"));
        transaction.setCurrency("INR");
        transaction.setCreatedAt(
                Instant.parse("2026-01-10T10:00:00Z"));

        FraudEvaluationResponse evaluation =
                new FraudEvaluationResponse();

        evaluation.setTransactionId(transactionId);
        evaluation.setDecision("REVIEW");
        evaluation.setRiskScore(65);
        evaluation.setTriggeredRules(
                List.of("HIGH_TRANSACTION_VELOCITY"));
        evaluation.setEvaluatedAt(
                Instant.parse("2026-01-10T10:01:00Z"));

        when(fraudQueryService.isFraudQuery(message))
                .thenReturn(true);

        when(transactionQueryService.getRecentAuthorizedTransactions(
                customerId, 5))
                .thenReturn(List.of(transaction));

        when(fraudQueryService.getEvaluation(transactionId))
                .thenReturn(Optional.of(evaluation));

        aiChatService.generateResponse(message, customerId);

        assertSystemPromptContains(
                "REVIEW",
                "65",
                "HIGH_TRANSACTION_VELOCITY"
        );
    }

    @Test
    void generateResponse_whenFraudEvaluationDoesNotExist_shouldNotInventDecision() {

        String message = "Check suspicious fraud activity";

        UUID transactionId = UUID.randomUUID();

        TransactionLookupResponse transaction =
                new TransactionLookupResponse();

        transaction.setTransactionId(transactionId);
        transaction.setStatus("SUCCESS");
        transaction.setType("TRANSFER");
        transaction.setAmount(new BigDecimal("1000.00"));
        transaction.setCurrency("INR");

        when(fraudQueryService.isFraudQuery(message))
                .thenReturn(true);

        when(transactionQueryService.getRecentAuthorizedTransactions(
                customerId, 5))
                .thenReturn(List.of(transaction));

        when(fraudQueryService.getEvaluation(transactionId))
                .thenReturn(Optional.empty());

        aiChatService.generateResponse(message, customerId);

        assertSystemPromptContains(
                "No saved fraud evaluation was found"
        );
    }

    // ---------------------------------------------------------
    // ACCOUNT BALANCE LOOKUP
    // ---------------------------------------------------------

    @Test
    void generateResponse_whenBalanceQueryHasNoAccounts_shouldNotInventBalance() {

        String message = "What is my account balance?";

        when(accountQueryService.isBalanceQuery(message))
                .thenReturn(true);

        when(accountQueryService.getAuthorizedAccounts(customerId))
                .thenReturn(List.of());

        aiChatService.generateResponse(message, customerId);

        assertSystemPromptContains(
                "No account records were found"
        );
    }

    @Test
    void generateResponse_whenAccountHasNoBalance_shouldNotInventBalance() {

        String message = "What is my account balance?";

        AccountLookupResponse account = new AccountLookupResponse();

        account.setAccountId(UUID.randomUUID());
        account.setCustomerId(customerId);
        account.setBalance(null);
        account.setCurrency("INR");
        account.setStatus("ACTIVE");

        when(accountQueryService.isBalanceQuery(message))
                .thenReturn(true);

        when(accountQueryService.getAuthorizedAccounts(customerId))
                .thenReturn(List.of(account));

        aiChatService.generateResponse(message, customerId);

        assertSystemPromptContains(
                "did not contain a usable balance"
        );
    }

    @Test
    void generateResponse_whenAccountBalanceExists_shouldIncludeBalanceContext() {

        String message = "What is my account balance?";

        AccountLookupResponse account = new AccountLookupResponse();

        account.setAccountId(UUID.randomUUID());
        account.setCustomerId(customerId);
        account.setBalance(new BigDecimal("50000.00"));
        account.setCurrency("INR");
        account.setStatus("ACTIVE");

        when(accountQueryService.isBalanceQuery(message))
                .thenReturn(true);

        when(accountQueryService.getAuthorizedAccounts(customerId))
                .thenReturn(List.of(account));

        aiChatService.generateResponse(message, customerId);

        assertSystemPromptContains(
                "50000.00",
                "INR",
                "ACTIVE"
        );
    }

    // ---------------------------------------------------------
    // AI RESPONSE AND EXCEPTION HANDLING
    // ---------------------------------------------------------

    @Test
    void generateResponse_whenAIResponseIsNull_shouldThrowAIServiceException() {

        when(responseSpec.content()).thenReturn(null);

        AIServiceException exception = assertThrows(
                AIServiceException.class,
                () -> aiChatService.generateResponse("Hello", customerId)
        );

        assertEquals(
                "AI service returned an empty response",
                exception.getMessage()
        );
    }

    @Test
    void generateResponse_whenAIResponseIsBlank_shouldThrowAIServiceException() {

        when(responseSpec.content()).thenReturn("   ");

        AIServiceException exception = assertThrows(
                AIServiceException.class,
                () -> aiChatService.generateResponse("Hello", customerId)
        );

        assertEquals(
                "AI service returned an empty response",
                exception.getMessage()
        );
    }

    @Test
    void generateResponse_whenAIClientThrowsException_shouldWrapException() {

        when(requestSpec.call())
                .thenThrow(new RuntimeException("AI provider unavailable"));

        AIServiceException exception = assertThrows(
                AIServiceException.class,
                () -> aiChatService.generateResponse("Hello", customerId)
        );

        assertEquals(
                "Unable to generate an AI response at this time",
                exception.getMessage()
        );

        assertInstanceOf(RuntimeException.class, exception.getCause());

        assertEquals(
                "AI provider unavailable",
                exception.getCause().getMessage()
        );
    }

    @Test
    void generateResponse_whenGuardrailThrowsAIServiceException_shouldPropagateIt() {

        when(aiResponseGuardrailService.validateAndSanitize(anyString()))
                .thenThrow(new AIServiceException("Guardrail failed", null));

        AIServiceException exception = assertThrows(
                AIServiceException.class,
                () -> aiChatService.generateResponse("Hello", customerId)
        );

        assertEquals("Guardrail failed", exception.getMessage());
    }
}
