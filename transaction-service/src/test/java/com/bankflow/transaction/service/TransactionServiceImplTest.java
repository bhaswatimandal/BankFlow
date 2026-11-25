package com.bankflow.transaction.service;

import com.bankflow.transaction.client.AccountServiceClient;
import com.bankflow.transaction.client.FraudServiceClient;
import com.bankflow.transaction.dto.AccountAmountRequest;
import com.bankflow.transaction.dto.AccountResponse;
import com.bankflow.transaction.dto.FraudEvaluationRequest;
import com.bankflow.transaction.dto.FraudEvaluationResponse;
import com.bankflow.transaction.dto.TransactionRequest;
import com.bankflow.transaction.dto.TransactionResponse;
import com.bankflow.transaction.entity.Transaction;
import com.bankflow.transaction.enums.TransactionStatus;
import com.bankflow.transaction.enums.TransactionType;
import com.bankflow.transaction.exception.TransactionNotFoundException;
import com.bankflow.transaction.producer.AuditKafkaProducer;
import com.bankflow.transaction.producer.NotificationProducer;
import com.bankflow.transaction.repository.TransactionRepository;
import com.bankflow.transaction.utils.TransactionMapper;
import com.bankflow.transaction.security.CustomerAuthorizationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TransactionServiceImplTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private TransactionMapper transactionMapper;

    @Mock
    private AccountServiceClient accountServiceClient;

    @Mock
    private FraudServiceClient fraudServiceClient;
    
    @Mock
    private CustomerAuthorizationService customerAuthorizationService;

    @Mock
    private IdempotencyService idempotencyService;

    @Mock
    private AuditKafkaProducer auditKafkaProducer;

    @Mock
    private NotificationProducer notificationProducer;

    @InjectMocks
    private TransactionServiceImpl transactionService;

    private UUID sourceAccountId;
    private UUID destinationAccountId;

    @BeforeEach
    void setUp() {

        MockitoAnnotations.openMocks(this);

        sourceAccountId =
                UUID.fromString(
                        "550e8400-e29b-41d4-a716-446655440001");

        destinationAccountId =
                UUID.fromString(
                        "550e8400-e29b-41d4-a716-446655440002");

        when(fraudServiceClient.evaluateTransaction(
                any(FraudEvaluationRequest.class)))
                .thenReturn(createApprovedFraudResponse());
    }

    // =========================================================
    // Helper Methods
    // =========================================================

    private TransactionRequest createValidTransactionRequest(
            String idempotencyKey) {

        TransactionRequest request =
                new TransactionRequest();

        request.setSourceAccountId(
                sourceAccountId);

        request.setDestinationAccountId(
                destinationAccountId);

        request.setAmount(
                new BigDecimal("1000.00"));

        request.setCurrency("INR");

        request.setType(
                TransactionType.TRANSFER);

        request.setIdempotencyKey(
                idempotencyKey);

        return request;
    }

    private AccountResponse createActiveInrAccount() {

        AccountResponse response =
                new AccountResponse();

        response.setCustomerId(UUID.randomUUID());
        response.setCurrency("INR");
        response.setStatus("ACTIVE");

        return response;
    }

    private FraudEvaluationResponse createApprovedFraudResponse() {

        FraudEvaluationResponse response =
                new FraudEvaluationResponse();

        response.setDecision("APPROVE");
        response.setRiskScore(0);
        response.setTriggeredRules(List.of());

        return response;
    }

    private void stubValidAccounts(TransactionRequest request) {

        AccountResponse sourceAccount = createActiveInrAccount();
        AccountResponse destinationAccount = createActiveInrAccount();

        UUID customerId = sourceAccount.getCustomerId();

        when(customerAuthorizationService.getAuthenticatedCustomerId())
                .thenReturn(customerId);

        // Source account lookup
        when(accountServiceClient.getAccount(
                request.getSourceAccountId()))
                .thenReturn(sourceAccount);

        // Destination lookup during account validation
        when(accountServiceClient.getAccountForTransaction(
                request.getDestinationAccountId()))
                .thenReturn(destinationAccount);

        // Destination lookup during ownership validation
        when(accountServiceClient.getAccount(
                request.getDestinationAccountId()))
                .thenReturn(destinationAccount);
    }
    private Transaction createTransactionWithStatus(
            TransactionStatus status) {

        Transaction transaction =
                new Transaction();

        ReflectionTestUtils.setField(
                transaction,
                "id",
                UUID.randomUUID());

        transaction.setSourceAccountId(
                sourceAccountId);

        transaction.setDestinationAccountId(
                destinationAccountId);

        transaction.setAmount(
                new BigDecimal("1000.00"));

        transaction.setCurrency("INR");

        transaction.setType(
                TransactionType.TRANSFER);

        transaction.setIdempotencyKey(
                "TEST-IDEMPOTENCY");

        transaction.setStatus(status);

        return transaction;
    }

    private void stubSuccessfulMoneyMovement() {

        when(accountServiceClient.debitAccount(
                any(UUID.class),
                any(AccountAmountRequest.class)))
                .thenReturn(
                        new AccountResponse());

        when(accountServiceClient.creditAccount(
                any(UUID.class),
                any(AccountAmountRequest.class)))
                .thenReturn(
                        new AccountResponse());
    }

    // =========================================================
    // CREATE TRANSACTION - SUCCESS
    // =========================================================

    @Test
    void testCreateTransaction() {

        TransactionRequest request =
                createValidTransactionRequest(
                        "TXN-TEST-001");

        Transaction transaction =
                createTransactionWithStatus(
                        TransactionStatus.PENDING);

        TransactionResponse response =
                new TransactionResponse();

        stubValidAccounts(request);
        stubSuccessfulMoneyMovement();

        when(transactionRepository.findByIdempotencyKey(
                request.getIdempotencyKey()))
                .thenReturn(Optional.empty());

        when(transactionRepository.saveAndFlush(
                any(Transaction.class)))
                .thenReturn(transaction);

        when(transactionMapper.toResponse(
                transaction))
                .thenReturn(response);

        TransactionResponse result =
                transactionService.createTransaction(
                        request);

        assertNotNull(result);

        assertEquals(
                response,
                result);

        assertEquals(
                TransactionStatus.COMPLETED,
                transaction.getStatus());

        verify(accountServiceClient)
                .getAccount(
                        sourceAccountId);

        verify(accountServiceClient)
        .getAccountForTransaction(destinationAccountId);

        verify(fraudServiceClient)
                .evaluateTransaction(
                        any(FraudEvaluationRequest.class));

        verify(accountServiceClient)
                .debitAccount(
                        eq(sourceAccountId),
                        any(AccountAmountRequest.class));

        verify(accountServiceClient)
                .creditAccount(
                        eq(destinationAccountId),
                        any(AccountAmountRequest.class));

        verify(transactionMapper)
                .toResponse(transaction);
    }

    // =========================================================
    // CREATE TRANSACTION - IDEMPOTENCY
    // =========================================================

    @Test
    void testCreateTransactionWhenIdempotencyKeyAlreadyExists() {

        TransactionRequest request =
                createValidTransactionRequest(
                        "TXN-TEST-002");

        Transaction existingTransaction =
                createTransactionWithStatus(
                        TransactionStatus.COMPLETED);

        TransactionResponse existingResponse =
                new TransactionResponse();
        stubAuthenticatedCustomerAccounts();
        when(transactionRepository.findByIdempotencyKey(
                request.getIdempotencyKey()))
                .thenReturn(Optional.of(existingTransaction));

        when(transactionMapper.toResponse(
                existingTransaction))
                .thenReturn(existingResponse);
        
        AccountResponse existingSourceAccount = createActiveInrAccount();

        when(accountServiceClient.getAccount(
                existingTransaction.getSourceAccountId()))
                .thenReturn(existingSourceAccount);

        when(customerAuthorizationService.getAuthenticatedCustomerId())
                .thenReturn(existingSourceAccount.getCustomerId());

        TransactionResponse result =
                transactionService.createTransaction(
                        request);

        assertEquals(
                existingResponse,
                result);

        verify(transactionRepository)
                .findByIdempotencyKey(
                        request.getIdempotencyKey());

        verify(transactionRepository, never())
                .save(any(Transaction.class));

        verify(accountServiceClient).getAccount(
                existingTransaction.getSourceAccountId());

        verify(accountServiceClient, never()).debitAccount(
                any(UUID.class),
                any(AccountAmountRequest.class));
    }

    @Test
    void testCreateTransactionWhenConcurrentRequestWinsDatabaseRace() {

        TransactionRequest request =
                createValidTransactionRequest("TXN-RACE-001");

        Transaction existingTransaction =
                createTransactionWithStatus(
                        TransactionStatus.PROCESSING);

        TransactionResponse existingResponse =
                new TransactionResponse();

        stubValidAccounts(request);

        when(transactionRepository.findByIdempotencyKey(
                request.getIdempotencyKey()))
                .thenReturn(Optional.empty());

        when(transactionRepository.saveAndFlush(
                any(Transaction.class)))
                .thenThrow(
                        new DataIntegrityViolationException(
                                "Duplicate idempotency key"));

        when(idempotencyService.findExistingTransaction(
                request.getIdempotencyKey()))
                .thenReturn(existingTransaction);

        when(transactionMapper.toResponse(
                existingTransaction))
                .thenReturn(existingResponse);

        TransactionResponse result =
                transactionService.createTransaction(request);

        assertEquals(existingResponse, result);

        verify(idempotencyService)
                .findExistingTransaction(
                        request.getIdempotencyKey());

        verify(accountServiceClient, never())
                .debitAccount(
                        any(UUID.class),
                        any(AccountAmountRequest.class));
    }
    // =========================================================
    // CREATE TRANSACTION - ACCOUNT VALIDATION
    // =========================================================

    @Test
    void testCreateTransactionWhenSourceAccountIsNotActive() {

        TransactionRequest request =
                createValidTransactionRequest(
                        "TXN-INACTIVE-SOURCE");

        AccountResponse sourceAccount =
                createActiveInrAccount();

        sourceAccount.setStatus("BLOCKED");

        when(transactionRepository.findByIdempotencyKey(
                request.getIdempotencyKey()))
                .thenReturn(Optional.empty());

        when(accountServiceClient.getAccount(
                sourceAccountId))
                .thenReturn(sourceAccount);

        when(accountServiceClient.getAccountForTransaction(
                destinationAccountId))
                .thenReturn(
                        createActiveInrAccount());

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.createTransaction(
                        request));

        verify(transactionRepository, never())
                .saveAndFlush(any(Transaction.class));

        verify(accountServiceClient, never())
                .debitAccount(
                        any(UUID.class),
                        any(AccountAmountRequest.class));

        verify(accountServiceClient, never())
                .creditAccount(
                        any(UUID.class),
                        any(AccountAmountRequest.class));
    }

    @Test
    void testCreateTransactionWhenDestinationAccountIsNotActive() {

        TransactionRequest request =
                createValidTransactionRequest(
                        "TXN-INACTIVE-DESTINATION");

        AccountResponse sourceAccount =
                createActiveInrAccount();

        AccountResponse destinationAccount =
                createActiveInrAccount();

        destinationAccount.setStatus("CLOSED");

        when(transactionRepository.findByIdempotencyKey(
                request.getIdempotencyKey()))
                .thenReturn(Optional.empty());

        // Source account lookup
        when(accountServiceClient.getAccount(sourceAccountId))
                .thenReturn(sourceAccount);

        // Destination account lookup during validation
        when(accountServiceClient.getAccountForTransaction(
                destinationAccountId))
                .thenReturn(destinationAccount);

        // Destination account lookup during ownership validation
        when(accountServiceClient.getAccount(destinationAccountId))
                .thenReturn(destinationAccount);

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.createTransaction(request));

        verify(transactionRepository, never())
                .saveAndFlush(any(Transaction.class));

        verify(accountServiceClient, never())
                .debitAccount(
                        any(UUID.class),
                        any(AccountAmountRequest.class));
    }
    @Test
    void testCreateTransactionWhenSourceCurrencyDoesNotMatch() {

        TransactionRequest request =
                createValidTransactionRequest(
                        "TXN-SOURCE-CURRENCY");

        AccountResponse sourceAccount =
                createActiveInrAccount();

        sourceAccount.setCurrency("USD");

        when(transactionRepository.findByIdempotencyKey(
                request.getIdempotencyKey()))
                .thenReturn(Optional.empty());

        when(accountServiceClient.getAccount(
                sourceAccountId))
                .thenReturn(sourceAccount);

        when(accountServiceClient.getAccountForTransaction(
                destinationAccountId))
                .thenReturn(
                        createActiveInrAccount());
        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.createTransaction(
                        request));

        verify(transactionRepository, never())
                .saveAndFlush(any(Transaction.class));
    }

    @Test
    void testCreateTransactionWhenDestinationCurrencyDoesNotMatch() {

        TransactionRequest request =
                createValidTransactionRequest("TXN-DEST-CURRENCY");

        AccountResponse sourceAccount = createActiveInrAccount();

        AccountResponse destinationAccount = createActiveInrAccount();
        destinationAccount.setCurrency("USD");

        when(customerAuthorizationService.getAuthenticatedCustomerId())
                .thenReturn(sourceAccount.getCustomerId());

        when(accountServiceClient.getAccount(sourceAccountId))
                .thenReturn(sourceAccount);

        when(accountServiceClient.getAccountForTransaction(destinationAccountId))
                .thenReturn(destinationAccount);

        when(accountServiceClient.getAccount(destinationAccountId))
                .thenReturn(destinationAccount);

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.createTransaction(request));

        verify(transactionRepository, never())
                .saveAndFlush(any(Transaction.class));

        verify(accountServiceClient, never())
                .debitAccount(
                        any(UUID.class),
                        any(AccountAmountRequest.class));
    }

    @Test
    void testCreateTransactionWhenAccountServiceReturnsNotFound() {

        TransactionRequest request =
                createValidTransactionRequest(
                        "TXN-ACCOUNT-NOT-FOUND");

        when(transactionRepository.findByIdempotencyKey(
                request.getIdempotencyKey()))
                .thenReturn(Optional.empty());

        when(accountServiceClient.getAccount(
                sourceAccountId))
                .thenThrow(
                        HttpClientErrorException.create(
                                org.springframework.http.HttpStatus.NOT_FOUND,
                                "Not Found",
                                org.springframework.http.HttpHeaders.EMPTY,
                                null,
                                null));

        assertThrows(
                HttpClientErrorException.class,
                () -> transactionService.createTransaction(
                        request));

        verify(transactionRepository, never())
                .saveAndFlush(any(Transaction.class));
    }

    // =========================================================
    // CREATE TRANSACTION - FRAUD DECISION
    // =========================================================

    @Test
    void testCreateTransactionWhenFraudBlocksTransaction() {

        TransactionRequest request =
                createValidTransactionRequest(
                        "TXN-FRAUD-BLOCK");

        Transaction transaction =
                createTransactionWithStatus(
                        TransactionStatus.PENDING);

        TransactionResponse response =
                new TransactionResponse();

        stubValidAccounts(request);

        when(transactionRepository.findByIdempotencyKey(
                request.getIdempotencyKey()))
                .thenReturn(Optional.empty());

        when(transactionRepository.saveAndFlush(
                any(Transaction.class)))
                .thenReturn(transaction);

        FraudEvaluationResponse fraudResponse =
                new FraudEvaluationResponse();

        fraudResponse.setTransactionId(
                transaction.getId());

        fraudResponse.setDecision("BLOCK");
        fraudResponse.setRiskScore(90);
        fraudResponse.setTriggeredRules(
                List.of("HIGH_TRANSACTION_RISK"));

        when(fraudServiceClient.evaluateTransaction(
                any(FraudEvaluationRequest.class)))
                .thenReturn(fraudResponse);

        when(transactionMapper.toResponse(transaction))
                .thenReturn(response);

        TransactionResponse result =
                transactionService.createTransaction(
                        request);

        assertEquals(
                response,
                result);

        assertEquals(
                TransactionStatus.FAILED,
                transaction.getStatus());

        verify(fraudServiceClient)
                .evaluateTransaction(
                        any(FraudEvaluationRequest.class));

        verify(accountServiceClient, never())
                .debitAccount(
                        any(UUID.class),
                        any(AccountAmountRequest.class));

        verify(accountServiceClient, never())
                .creditAccount(
                        any(UUID.class),
                        any(AccountAmountRequest.class));
    }

    @Test
    void testCreateTransactionWhenFraudRequiresReview() {

        TransactionRequest request =
                createValidTransactionRequest(
                        "TXN-FRAUD-REVIEW");

        Transaction transaction =
                createTransactionWithStatus(
                        TransactionStatus.PENDING);

        TransactionResponse response =
                new TransactionResponse();

        stubValidAccounts(request);

        when(transactionRepository.findByIdempotencyKey(
                request.getIdempotencyKey()))
                .thenReturn(Optional.empty());

        when(transactionRepository.saveAndFlush(
                any(Transaction.class)))
                .thenReturn(transaction);

        FraudEvaluationResponse fraudResponse =
                new FraudEvaluationResponse();

        fraudResponse.setTransactionId(
                transaction.getId());

        fraudResponse.setDecision("REVIEW");
        fraudResponse.setRiskScore(40);
        fraudResponse.setTriggeredRules(
                List.of("HIGH_TRANSACTION_VELOCITY"));

        when(fraudServiceClient.evaluateTransaction(
                any(FraudEvaluationRequest.class)))
                .thenReturn(fraudResponse);

        when(transactionMapper.toResponse(transaction))
                .thenReturn(response);

        TransactionResponse result =
                transactionService.createTransaction(
                        request);

        assertEquals(
                response,
                result);

        assertEquals(
                TransactionStatus.FAILED,
                transaction.getStatus());

        verify(fraudServiceClient)
                .evaluateTransaction(
                        any(FraudEvaluationRequest.class));

        verify(accountServiceClient, never())
                .debitAccount(
                        any(UUID.class),
                        any(AccountAmountRequest.class));

        verify(accountServiceClient, never())
                .creditAccount(
                        any(UUID.class),
                        any(AccountAmountRequest.class));
    }

    // =========================================================
    // CREATE TRANSACTION - DEBIT FAILURE
    // =========================================================

    @Test
    void testCreateTransactionWhenDebitIsRejected() {

        TransactionRequest request =
                createValidTransactionRequest(
                        "TXN-DEBIT-FAIL");

        Transaction transaction =
                createTransactionWithStatus(
                        TransactionStatus.PENDING);

        TransactionResponse response =
                new TransactionResponse();

        stubValidAccounts(request);

        when(transactionRepository.findByIdempotencyKey(
                request.getIdempotencyKey()))
                .thenReturn(Optional.empty());

        when(transactionRepository.saveAndFlush(
                any(Transaction.class)))
                .thenReturn(transaction);

        when(accountServiceClient.debitAccount(
                any(UUID.class),
                any(AccountAmountRequest.class)))
                .thenThrow(
                        new HttpClientErrorException(
                                org.springframework.http.HttpStatus.BAD_REQUEST));

        when(transactionMapper.toResponse(transaction))
                .thenReturn(response);

        TransactionResponse result =
                transactionService.createTransaction(
                        request);

        assertEquals(
                response,
                result);

        assertEquals(
                TransactionStatus.FAILED,
                transaction.getStatus());

        verify(accountServiceClient)
                .debitAccount(
                        eq(sourceAccountId),
                        any(AccountAmountRequest.class));

        verify(accountServiceClient, never())
                .creditAccount(
                        any(UUID.class),
                        any(AccountAmountRequest.class));
    }

    // =========================================================
    // CREATE TRANSACTION - CREDIT FAILURE + COMPENSATION
    // =========================================================

    @Test
    void testCreateTransactionWhenCreditFailsAndCompensationSucceeds() {

        TransactionRequest request =
                createValidTransactionRequest(
                        "TXN-CREDIT-FAIL-COMPENSATE");

        Transaction transaction =
                createTransactionWithStatus(
                        TransactionStatus.PENDING);

        TransactionResponse response =
                new TransactionResponse();

        stubValidAccounts(request);

        when(transactionRepository.findByIdempotencyKey(
                request.getIdempotencyKey()))
                .thenReturn(Optional.empty());

        when(transactionRepository.saveAndFlush(
                any(Transaction.class)))
                .thenReturn(transaction);

        when(accountServiceClient.debitAccount(
                any(UUID.class),
                any(AccountAmountRequest.class)))
                .thenReturn(
                        new AccountResponse());

        when(accountServiceClient.creditAccount(
                eq(destinationAccountId),
                any(AccountAmountRequest.class)))
                .thenThrow(
                        new HttpClientErrorException(
                                org.springframework.http.HttpStatus.BAD_REQUEST));

        when(accountServiceClient.creditAccount(
                eq(sourceAccountId),
                any(AccountAmountRequest.class)))
                .thenReturn(
                        new AccountResponse());

        when(transactionMapper.toResponse(transaction))
                .thenReturn(response);

        TransactionResponse result =
                transactionService.createTransaction(
                        request);

        assertEquals(
                response,
                result);

        assertEquals(
                TransactionStatus.FAILED,
                transaction.getStatus());

        verify(accountServiceClient)
                .debitAccount(
                        eq(sourceAccountId),
                        any(AccountAmountRequest.class));

        verify(accountServiceClient)
                .creditAccount(
                        eq(destinationAccountId),
                        any(AccountAmountRequest.class));

        verify(accountServiceClient)
                .creditAccount(
                        eq(sourceAccountId),
                        any(AccountAmountRequest.class));
    }

    @Test
    void testCreateTransactionWhenCreditFailsAndCompensationFails() {

        TransactionRequest request =
                createValidTransactionRequest(
                        "TXN-COMPENSATION-FAIL");

        Transaction transaction =
                createTransactionWithStatus(
                        TransactionStatus.PENDING);

        TransactionResponse response =
                new TransactionResponse();

        stubValidAccounts(request);

        when(transactionRepository.findByIdempotencyKey(
                request.getIdempotencyKey()))
                .thenReturn(Optional.empty());

        when(transactionRepository.saveAndFlush(
                any(Transaction.class)))
                .thenReturn(transaction);

        when(accountServiceClient.debitAccount(
                any(UUID.class),
                any(AccountAmountRequest.class)))
                .thenReturn(
                        new AccountResponse());

        when(accountServiceClient.creditAccount(
                eq(destinationAccountId),
                any(AccountAmountRequest.class)))
                .thenThrow(
                        new HttpClientErrorException(
                                org.springframework.http.HttpStatus.BAD_REQUEST));

        when(accountServiceClient.creditAccount(
                eq(sourceAccountId),
                any(AccountAmountRequest.class)))
                .thenThrow(
                        new RuntimeException(
                                "Compensation failed"));

        when(transactionMapper.toResponse(transaction))
                .thenReturn(response);

        TransactionResponse result =
                transactionService.createTransaction(
                        request);

        assertEquals(
                response,
                result);

        assertEquals(
                TransactionStatus.PROCESSING,
                transaction.getStatus());

        verify(accountServiceClient)
                .creditAccount(
                        eq(destinationAccountId),
                        any(AccountAmountRequest.class));

        verify(accountServiceClient)
                .creditAccount(
                        eq(sourceAccountId),
                        any(AccountAmountRequest.class));
    }

    // =========================================================
    // CREATE TRANSACTION - COMMUNICATION FAILURE
    // =========================================================

    @Test
    void testCreateTransactionWhenDebitCommunicationFails() {

        TransactionRequest request =
                createValidTransactionRequest(
                        "TXN-DEBIT-COMMUNICATION");

        Transaction transaction =
                createTransactionWithStatus(
                        TransactionStatus.PENDING);

        stubValidAccounts(request);

        when(transactionRepository.findByIdempotencyKey(
                request.getIdempotencyKey()))
                .thenReturn(Optional.empty());

        when(transactionRepository.saveAndFlush(
                any(Transaction.class)))
                .thenReturn(transaction);

        when(accountServiceClient.debitAccount(
                any(UUID.class),
                any(AccountAmountRequest.class)))
                .thenThrow(
                        new ResourceAccessException(
                                "Account Service timeout"));

        assertThrows(
                ResourceAccessException.class,
                () -> transactionService.createTransaction(
                        request));

        verify(accountServiceClient)
                .debitAccount(
                        eq(sourceAccountId),
                        any(AccountAmountRequest.class));

        verify(accountServiceClient, never())
                .creditAccount(
                        any(UUID.class),
                        any(AccountAmountRequest.class));
    }

    // =========================================================
    // OPERATION ID VERIFICATION
    // =========================================================

    @Test
    void testCreateTransactionUsesTransactionIdAsOperationId() {

        TransactionRequest request =
                createValidTransactionRequest(
                        "TXN-OPERATION-ID");

        Transaction transaction =
                createTransactionWithStatus(
                        TransactionStatus.PENDING);

        stubValidAccounts(request);

        stubSuccessfulMoneyMovement();

        when(transactionRepository.findByIdempotencyKey(
                request.getIdempotencyKey()))
                .thenReturn(Optional.empty());

        when(transactionRepository.saveAndFlush(
                any(Transaction.class)))
                .thenReturn(transaction);

        when(transactionMapper.toResponse(transaction))
                .thenReturn(
                        new TransactionResponse());

        transactionService.createTransaction(
                request);

        ArgumentCaptor<AccountAmountRequest> debitCaptor =
                ArgumentCaptor.forClass(
                        AccountAmountRequest.class);

        ArgumentCaptor<AccountAmountRequest> creditCaptor =
                ArgumentCaptor.forClass(
                        AccountAmountRequest.class);

        verify(accountServiceClient)
                .debitAccount(
                        eq(sourceAccountId),
                        debitCaptor.capture());

        verify(accountServiceClient)
                .creditAccount(
                        eq(destinationAccountId),
                        creditCaptor.capture());

        assertEquals(
                transaction.getId(),
                debitCaptor.getValue()
                        .getOperationId());

        assertEquals(
                transaction.getId(),
                creditCaptor.getValue()
                        .getOperationId());
    }

    // =========================================================
    // GET TRANSACTION BY ID
    // =========================================================

    @Test
    void testGetTransactionById() {

        UUID transactionId =
                UUID.randomUUID();

        Transaction transaction =
                new Transaction();

        TransactionResponse response =
                new TransactionResponse();

        when(transactionRepository.findById(
                transactionId))
                .thenReturn(
                        Optional.of(transaction));
        AccountResponse sourceAccount = createActiveInrAccount();

        when(accountServiceClient.getAccount(transaction.getSourceAccountId()))
                .thenReturn(sourceAccount);

        when(customerAuthorizationService.getAuthenticatedCustomerId())
                .thenReturn(sourceAccount.getCustomerId());

        when(transactionMapper.toResponse(
                transaction))
                .thenReturn(response);

        TransactionResponse result =
                transactionService.getTransactionById(
                        transactionId);

        assertNotNull(result);

        assertEquals(
                response,
                result);

        verify(transactionRepository)
                .findById(transactionId);

        verify(transactionMapper)
                .toResponse(transaction);
    }

    @Test
    void testGetTransactionByIdWhenTransactionNotFound() {

        UUID transactionId =
                UUID.randomUUID();

        when(transactionRepository.findById(
                transactionId))
                .thenReturn(
                        Optional.empty());

        assertThrows(
                TransactionNotFoundException.class,
                () -> transactionService
                        .getTransactionById(transactionId));

        verify(transactionRepository)
                .findById(transactionId);

        verifyNoInteractions(
                transactionMapper);
    }

    // =========================================================
    // UPDATE STATUS
    // =========================================================

    @Test
    void testUpdateTransactionStatus() {
    	setAdminAuthentication();

        UUID transactionId =
                UUID.randomUUID();

        Transaction transaction =
                new Transaction();

        transaction.setStatus(
                TransactionStatus.PROCESSING);

        TransactionResponse response =
                new TransactionResponse();

        when(transactionRepository.findById(transactionId))
                .thenReturn(
                        Optional.of(transaction));

        when(transactionRepository.saveAndFlush(transaction))
                .thenReturn(transaction);

        when(transactionMapper.toResponse(transaction))
                .thenReturn(response);

        TransactionResponse result =
                transactionService.updateTransactionStatus(
                        transactionId,
                        TransactionStatus.COMPLETED);

        assertNotNull(result);

        assertEquals(
                response,
                result);

        assertEquals(
                TransactionStatus.COMPLETED,
                transaction.getStatus());

        verify(transactionRepository)
                .findById(transactionId);

        verify(transactionRepository)
                .saveAndFlush(transaction);

        verify(transactionMapper)
                .toResponse(transaction);
    }

    @Test
    void testUpdateTransactionStatusWhenTransactionNotFound() {

        UUID transactionId =
                UUID.randomUUID();

        when(transactionRepository.findById(transactionId))
                .thenReturn(
                        Optional.empty());

        assertThrows(
                TransactionNotFoundException.class,
                () -> transactionService.updateTransactionStatus(
                        transactionId,
                        TransactionStatus.COMPLETED));

        verify(transactionRepository)
                .findById(transactionId);

        verify(transactionRepository, never())
                .save(any(Transaction.class));

        verifyNoInteractions(
                transactionMapper);
    }

    @Test
    void testUpdateTransactionStatusWhenCurrentStatusIsNotPending() {

        UUID transactionId =
                UUID.randomUUID();

        Transaction transaction =
                new Transaction();

        transaction.setStatus(
                TransactionStatus.COMPLETED);

        when(transactionRepository.findById(transactionId))
                .thenReturn(
                        Optional.of(transaction));

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.updateTransactionStatus(
                        transactionId,
                        TransactionStatus.FAILED));

        verify(transactionRepository)
                .findById(transactionId);

        verify(transactionRepository, never())
                .save(any(Transaction.class));

        verifyNoInteractions(
                transactionMapper);
    }

    // =========================================================
    // GET ALL
    // =========================================================

    @Test
    void testGetAllTransactions() {

        UUID customerId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();

        when(customerAuthorizationService.getAuthenticatedCustomerId())
                .thenReturn(customerId);

        AccountResponse accountResponse = new AccountResponse();
        accountResponse.setAccountId(accountId);
        accountResponse.setCustomerId(customerId);

        when(accountServiceClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of(accountResponse));

        Transaction transaction1 = new Transaction();
        transaction1.setSourceAccountId(accountId);

        Transaction transaction2 = new Transaction();
        transaction2.setSourceAccountId(accountId);

        TransactionResponse response1 = new TransactionResponse();
        TransactionResponse response2 = new TransactionResponse();

        when(transactionRepository.findAll(
                any(Specification.class)))
                .thenReturn(List.of(transaction1, transaction2));

        when(transactionMapper.toResponse(transaction1))
                .thenReturn(response1);

        when(transactionMapper.toResponse(transaction2))
                .thenReturn(response2);

        List<TransactionResponse> result =
                transactionService.getAllTransactions();

        assertEquals(2, result.size());
        assertEquals(response1, result.get(0));
        assertEquals(response2, result.get(1));

        verify(customerAuthorizationService)
                .getAuthenticatedCustomerId();

        verify(accountServiceClient)
                .getAccountsByCustomerId(customerId);

        verify(transactionRepository)
                .findAll(any(Specification.class));

        verify(transactionMapper).toResponse(transaction1);
        verify(transactionMapper).toResponse(transaction2);
    }

    // =========================================================
    // PAGINATION / FILTER / SORT
    // =========================================================

    @Test
    void testGetAllTransactionsWithPagination() {

        Transaction transaction =
                new Transaction();

        TransactionResponse response =
                new TransactionResponse();

        Page<Transaction> page =
                new PageImpl<>(
                        List.of(transaction));
        stubAuthenticatedCustomerAccounts();
        when(transactionRepository.findAll(
                any(Specification.class),
                any(Pageable.class)))
                .thenReturn(page);

        when(transactionMapper.toResponse(transaction))
                .thenReturn(response);

        Page<TransactionResponse> result =
                transactionService.getAllTransactions(
                        0,
                        10,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null);

        assertEquals(
                1,
                result.getContent().size());
    }

    @Test
    void testGetAllTransactionsWithCustomSorting() {
    	stubAuthenticatedCustomerAccounts();

        when(transactionRepository.findAll(
                any(Specification.class),
                any(Pageable.class)))
                .thenReturn(
                        new PageImpl<>(
                                List.of(
                                        new Transaction())));

        when(transactionMapper.toResponse(
                any(Transaction.class)))
                .thenReturn(
                        new TransactionResponse());

        Page<TransactionResponse> result =
                transactionService.getAllTransactions(
                        0,
                        10,
                        "amount",
                        "desc",
                        null,
                        null,
                        null,
                        null);

        assertEquals(
                1,
                result.getContent().size());
    }

    @Test
    void testGetAllTransactionsWithStatusFilter() {
    	stubAuthenticatedCustomerAccounts();

        when(transactionRepository.findAll(
                any(Specification.class),
                any(Pageable.class)))
                .thenReturn(
                        new PageImpl<>(
                                List.of(
                                        new Transaction())));

        when(transactionMapper.toResponse(
                any(Transaction.class)))
                .thenReturn(
                        new TransactionResponse());

        Page<TransactionResponse> result =
                transactionService.getAllTransactions(
                        0,
                        10,
                        null,
                        null,
                        TransactionStatus.PENDING,
                        null,
                        null,
                        null);

        assertEquals(
                1,
                result.getContent().size());
    }

    @Test
    void testGetAllTransactionsWithTypeFilter() {

        UUID customerId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();

        // Mock authenticated customer
        when(customerAuthorizationService.getAuthenticatedCustomerId())
                .thenReturn(customerId);

        // Mock customer's accounts
        AccountResponse accountResponse = new AccountResponse();
        accountResponse.setAccountId(accountId);
        accountResponse.setCustomerId(customerId);

        when(accountServiceClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of(accountResponse));

        // Create transaction with TRANSFER type
        Transaction transaction = new Transaction();
        transaction.setSourceAccountId(accountId);
        transaction.setType(TransactionType.TRANSFER);

        when(transactionRepository.findAll(
                any(Specification.class),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(transaction)));

        when(transactionMapper.toResponse(any(Transaction.class)))
                .thenReturn(new TransactionResponse());

        Page<TransactionResponse> result =
                transactionService.getAllTransactions(
                        0,
                        10,
                        null,
                        null,
                        null,
                        TransactionType.TRANSFER,
                        null,
                        null);

        assertEquals(1, result.getContent().size());

        verify(transactionRepository).findAll(
                any(Specification.class),
                any(Pageable.class));
    }
    
    @Test
    void testGetAllTransactionsWithMinimumAmountFilter() {
    	stubAuthenticatedCustomerAccounts();

        when(transactionRepository.findAll(
                any(Specification.class),
                any(Pageable.class)))
                .thenReturn(
                        new PageImpl<>(
                                List.of(
                                        new Transaction())));

        when(transactionMapper.toResponse(
                any(Transaction.class)))
                .thenReturn(
                        new TransactionResponse());

        Page<TransactionResponse> result =
                transactionService.getAllTransactions(
                        0,
                        10,
                        null,
                        null,
                        null,
                        null,
                        new BigDecimal("1000.00"),
                        null);

        assertEquals(
                1,
                result.getContent().size());
    }

    @Test
    void testGetAllTransactionsWithMaximumAmountFilter() {
    	stubAuthenticatedCustomerAccounts();

        when(transactionRepository.findAll(
                any(Specification.class),
                any(Pageable.class)))
                .thenReturn(
                        new PageImpl<>(
                                List.of(
                                        new Transaction())));

        when(transactionMapper.toResponse(
                any(Transaction.class)))
                .thenReturn(
                        new TransactionResponse());

        Page<TransactionResponse> result =
                transactionService.getAllTransactions(
                        0,
                        10,
                        null,
                        null,
                        null,
                        null,
                        null,
                        new BigDecimal("5000.00"));

        assertEquals(
                1,
                result.getContent().size());
    }

    @Test
    void testGetAllTransactionsWithCombinedFilters() {
    	stubAuthenticatedCustomerAccounts();

        when(transactionRepository.findAll(
                any(Specification.class),
                any(Pageable.class)))
                .thenReturn(
                        new PageImpl<>(
                                List.of(
                                        new Transaction())));

        when(transactionMapper.toResponse(
                any(Transaction.class)))
                .thenReturn(
                        new TransactionResponse());

        Page<TransactionResponse> result =
                transactionService.getAllTransactions(
                        0,
                        10,
                        null,
                        null,
                        TransactionStatus.PENDING,
                        TransactionType.TRANSFER,
                        new BigDecimal("1000.00"),
                        new BigDecimal("5000.00"));

        assertEquals(
                1,
                result.getContent().size());
    }

    // =========================================================
    // INVALID PAGINATION / SORTING
    // =========================================================

    @Test
    void testGetAllTransactionsWithInvalidAmountRange() {

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.getAllTransactions(
                        0,
                        10,
                        null,
                        null,
                        null,
                        null,
                        new BigDecimal("5000.00"),
                        new BigDecimal("1000.00")));

        verifyNoInteractions(
                transactionRepository);

        verifyNoInteractions(
                transactionMapper);
    }

    @Test
    void testGetAllTransactionsWithInvalidPageSize() {

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.getAllTransactions(
                        0,
                        0,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null));

        verifyNoInteractions(
                transactionRepository);

        verifyNoInteractions(
                transactionMapper);
    }

    @Test
    void testGetAllTransactionsWithInvalidPageNumber() {

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.getAllTransactions(
                        -1,
                        10,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null));

        verifyNoInteractions(
                transactionRepository);

        verifyNoInteractions(
                transactionMapper);
    }

    @Test
    void testGetAllTransactionsWithInvalidSortField() {

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.getAllTransactions(
                        0,
                        10,
                        "invalidField",
                        "asc",
                        null,
                        null,
                        null,
                        null));

        verifyNoInteractions(
                transactionRepository);

        verifyNoInteractions(
                transactionMapper);
    }

    @Test
    void testGetAllTransactionsWithInvalidSortDirection() {

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.getAllTransactions(
                        0,
                        10,
                        "amount",
                        "invalid",
                        null,
                        null,
                        null,
                        null));

        verifyNoInteractions(
                transactionRepository);

        verifyNoInteractions(
                transactionMapper);
    }

    @Test
    void testGetAllTransactionsWithMissingSortDirection() {

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.getAllTransactions(
                        0,
                        10,
                        "amount",
                        null,
                        null,
                        null,
                        null,
                        null));

        verifyNoInteractions(
                transactionRepository);

        verifyNoInteractions(
                transactionMapper);
    }

    // =========================================================
    // VALIDATION
    // =========================================================

    @Test
    void testCreateTransactionWhenSourceAndDestinationAreSame() {

        UUID accountId =
                UUID.randomUUID();

        TransactionRequest request =
                new TransactionRequest();

        request.setSourceAccountId(accountId);
        request.setDestinationAccountId(accountId);
        request.setAmount(
                new BigDecimal("1000.00"));
        request.setCurrency("INR");
        request.setType(
                TransactionType.TRANSFER);
        request.setIdempotencyKey(
                "TXN-TEST-003");

        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.createTransaction(
                        request));

        verifyNoInteractions(
                transactionRepository);

        verifyNoInteractions(
                transactionMapper);

        verifyNoInteractions(
                accountServiceClient);
    }
    
    private void setAdminAuthentication() {

        Instant now = Instant.now();

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claim("role", "ADMIN")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .build();

        JwtAuthenticationToken authentication =
                new JwtAuthenticationToken(
                        jwt,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }
    private void stubAuthenticatedCustomerAccounts() {

        UUID customerId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();

        when(customerAuthorizationService.getAuthenticatedCustomerId())
                .thenReturn(customerId);

        AccountResponse accountResponse = new AccountResponse();
        accountResponse.setAccountId(accountId);
        accountResponse.setCustomerId(customerId);

        when(accountServiceClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of(accountResponse));
    }
}