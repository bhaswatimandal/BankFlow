package com.bankflow.transaction.service;

import com.bankflow.transaction.client.AccountServiceClient;
import com.bankflow.transaction.client.FraudServiceClient;
import com.bankflow.transaction.dto.AccountAmountRequest;
import com.bankflow.transaction.dto.AccountResponse;
import com.bankflow.transaction.dto.AuditEvent;
import com.bankflow.transaction.dto.FraudEvaluationRequest;
import com.bankflow.transaction.dto.FraudEvaluationResponse;
import com.bankflow.transaction.dto.NotificationEvent;
import com.bankflow.transaction.dto.TransactionRequest;
import com.bankflow.transaction.dto.TransactionResponse;
import com.bankflow.transaction.entity.Transaction;
import com.bankflow.transaction.enums.TransactionStatus;
import com.bankflow.transaction.enums.TransactionType;
import com.bankflow.transaction.exception.TransactionNotFoundException;
import com.bankflow.transaction.producer.AuditKafkaProducer;
import com.bankflow.transaction.producer.NotificationProducer;
import com.bankflow.transaction.repository.TransactionRepository;
import com.bankflow.transaction.security.CustomerAuthorizationService;
import com.bankflow.transaction.specification.TransactionSpecification;
import com.bankflow.transaction.utils.AuditConstants;
import com.bankflow.transaction.utils.FraudConstants;
import com.bankflow.transaction.utils.NotificationConstants;
import com.bankflow.transaction.utils.TransactionConstants;
import com.bankflow.transaction.utils.TransactionMapper;
import com.bankflow.transaction.utils.TransactionValidator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class TransactionServiceImpl implements TransactionService {

    private static final Logger log =
            LoggerFactory.getLogger(
                    TransactionServiceImpl.class);

    private final TransactionRepository transactionRepository;
    private final TransactionMapper transactionMapper;
    private final IdempotencyService idempotencyService;
    private final AccountServiceClient accountServiceClient;
    private final FraudServiceClient fraudServiceClient;
    private final CustomerAuthorizationService customerAuthorizationService;
    private final AuditKafkaProducer auditKafkaProducer;
    private final NotificationProducer notificationProducer;
    private final TransactionFailureNotificationPublisher
    transactionFailureNotificationPublisher;

    private record ValidatedAccounts(
            AccountResponse sourceAccount,
            AccountResponse destinationAccount) {
    }

    public TransactionServiceImpl(
            TransactionRepository transactionRepository,
            TransactionMapper transactionMapper,
            IdempotencyService idempotencyService,
            AccountServiceClient accountServiceClient,
            FraudServiceClient fraudServiceClient,
            AuditKafkaProducer auditKafkaProducer,
            NotificationProducer notificationProducer, CustomerAuthorizationService customerAuthorizationService,
            TransactionFailureNotificationPublisher
            transactionFailureNotificationPublisher) {

        this.transactionRepository = transactionRepository;
        this.transactionMapper = transactionMapper;
        this.idempotencyService = idempotencyService;
        this.accountServiceClient = accountServiceClient;
        this.fraudServiceClient = fraudServiceClient;
        this.auditKafkaProducer = auditKafkaProducer;
        this.notificationProducer = notificationProducer;
        this.customerAuthorizationService = customerAuthorizationService;
        this.transactionFailureNotificationPublisher =
                transactionFailureNotificationPublisher;
    }

    @Override
    public TransactionResponse createTransaction(
            TransactionRequest request) {

        log.info(
                "Transaction creation started: sourceAccountId={}, destinationAccountId={}, type={}, currency={}",
                request.getSourceAccountId(),
                request.getDestinationAccountId(),
                request.getType(),
                request.getCurrency());

        // ---------------------------------------------------------
        // 1. Local validation
        // ---------------------------------------------------------

        TransactionValidator.validateAccountIds(
                request.getSourceAccountId(),
                request.getDestinationAccountId());

        TransactionValidator.validateAmount(
                request.getAmount());

        log.debug(
                "Local transaction validation completed");

        // ---------------------------------------------------------
        // 2. Idempotency check
        // ---------------------------------------------------------

        Optional<Transaction> existingTransaction =
                transactionRepository.findByIdempotencyKey(
                        request.getIdempotencyKey());

        if (existingTransaction.isPresent()) {
            Transaction existing = existingTransaction.get();

            AccountResponse existingSourceAccount =
                    accountServiceClient.getAccount(
                            existing.getSourceAccountId());

            customerAuthorizationService.validateCustomerOwnership(
                    existingSourceAccount.getCustomerId());

            log.info(
                    "Existing transaction found for idempotent request: transactionId={}, status={}",
                    existing.getId(),
                    existing.getStatus());

            return transactionMapper.toResponse(existing);
        }

        // ---------------------------------------------------------
        // 3. Validate source and destination accounts
        // ---------------------------------------------------------

        ValidatedAccounts validatedAccounts =
                validateAndGetAccounts(
                        request.getSourceAccountId(),
                        request.getDestinationAccountId(),
                        request.getCurrency());
        
        customerAuthorizationService.validateCustomerOwnership(
                validatedAccounts.sourceAccount().getCustomerId()
        );

        // ---------------------------------------------------------
        // 4. Create transaction with PENDING status
        // ---------------------------------------------------------

        Transaction transaction = new Transaction();

        transaction.setSourceAccountId(
                request.getSourceAccountId());

        transaction.setDestinationAccountId(
                request.getDestinationAccountId());

        transaction.setAmount(
                request.getAmount());

        transaction.setCurrency(
                request.getCurrency());

        transaction.setType(
                request.getType());

        transaction.setIdempotencyKey(
                request.getIdempotencyKey());

        transaction.setStatus(
                TransactionStatus.PENDING);

        // ---------------------------------------------------------
        // 5. Claim idempotency key
        // ---------------------------------------------------------

        try {

            transaction =
                    transactionRepository.saveAndFlush(
                            transaction);

            log.info(
                    "Transaction created and idempotency key claimed: transactionId={}, status={}",
                    transaction.getId(),
                    transaction.getStatus());

        } catch (DataIntegrityViolationException exception) {

            log.warn(
                    "Idempotency race detected while creating transaction");

            Transaction existingTransactionAfterConflict =
                    idempotencyService.findExistingTransaction(
                            request.getIdempotencyKey());

            if (existingTransactionAfterConflict != null) {

                validateTransactionOwnership(
                        existingTransactionAfterConflict);

                log.info(
                        "Returning existing transaction after authorized idempotency conflict: transactionId={}, status={}",
                        existingTransactionAfterConflict.getId(),
                        existingTransactionAfterConflict.getStatus());

                return transactionMapper.toResponse(
                        existingTransactionAfterConflict);
            }

            log.error(
                    "Transaction creation failed after idempotency conflict",
                    exception);

            throw exception;
        }

        // ---------------------------------------------------------
        // 6. Move transaction to PROCESSING
        // ---------------------------------------------------------

        TransactionValidator.validateStatusTransition(
                transaction.getStatus(),
                TransactionStatus.PROCESSING);

        transaction.setStatus(
                TransactionStatus.PROCESSING);

        transaction =
                transactionRepository.saveAndFlush(
                        transaction);

        log.info(
                "Transaction moved to PROCESSING: transactionId={}",
                transaction.getId());

        // ---------------------------------------------------------
        // 7. Fraud evaluation
        // ---------------------------------------------------------

        FraudEvaluationRequest fraudRequest =
                new FraudEvaluationRequest();

        fraudRequest.setTransactionId(
                transaction.getId());

        fraudRequest.setSourceAccountId(
                request.getSourceAccountId());

        fraudRequest.setDestinationAccountId(
                request.getDestinationAccountId());

        fraudRequest.setCustomerId(
                validatedAccounts.sourceAccount().getCustomerId());

        fraudRequest.setAmount(
                request.getAmount());

        fraudRequest.setCurrency(
                request.getCurrency());

        fraudRequest.setTransactionType(
                request.getType().name());

        log.info(
                "Fraud evaluation requested: transactionId={}",
                transaction.getId());

        FraudEvaluationResponse fraudResponse =
                fraudServiceClient.evaluateTransaction(
                        fraudRequest);

        log.info(
                "Fraud evaluation completed: transactionId={}, decision={}, riskScore={}",
                transaction.getId(),
                fraudResponse.getDecision(),
                fraudResponse.getRiskScore());

        if (FraudConstants.DECISION_BLOCK.equals(
                fraudResponse.getDecision())) {

            log.warn(
                    "Transaction blocked by Fraud Service: transactionId={}, riskScore={}, triggeredRules={}",
                    transaction.getId(),
                    fraudResponse.getRiskScore(),
                    fraudResponse.getTriggeredRules());

            return markTransactionAsFailed(transaction, "This transaction was blocked by BankFlow's fraud protection system. Please contact support if you believe this is an error.");
        }

        if (FraudConstants.DECISION_REVIEW.equals(
                fraudResponse.getDecision())) {

            log.warn(
                    "Transaction requires fraud review: transactionId={}, riskScore={}, triggeredRules={}",
                    transaction.getId(),
                    fraudResponse.getRiskScore(),
                    fraudResponse.getTriggeredRules());

            return markTransactionAsFailed(
            		transaction, "This transaction was stopped for a security review. Please contact support for assistance.");
        }

        if (!FraudConstants.DECISION_APPROVE.equals(
                fraudResponse.getDecision())) {

            log.error(
                    "Unexpected fraud decision received: transactionId={}, decision={}",
                    transaction.getId(),
                    fraudResponse.getDecision());

            return markTransactionAsFailed(transaction, "This transaction could not be approved by the fraud protection system.");
        }

        // ---------------------------------------------------------
        // 8. Debit source account
        // ---------------------------------------------------------

        try {

            log.info(
                    "Debit requested: transactionId={}, accountId={}",
                    transaction.getId(),
                    request.getSourceAccountId());

            debitSourceAccount(
                    request.getSourceAccountId(),
                    request.getAmount(),
                    transaction.getId());

            log.info(
                    "Debit completed or already processed: transactionId={}",
                    transaction.getId());

        } catch (HttpClientErrorException exception) {

            log.warn(
                    "Debit rejected by Account Service: transactionId={}, status={}",
                    transaction.getId(),
                    exception.getStatusCode());

            return markTransactionAsFailed(transaction, "The recipient account could not be credited. The amount was returned to your source account.");
        }

        // ---------------------------------------------------------
        // 9. Credit destination account
        // ---------------------------------------------------------

        try {

            log.info(
                    "Credit requested: transactionId={}, accountId={}",
                    transaction.getId(),
                    request.getDestinationAccountId());

            creditDestinationAccount(
                    request.getDestinationAccountId(),
                    request.getAmount(),
                    transaction.getId());

            log.info(
                    "Credit completed or already processed: transactionId={}",
                    transaction.getId());

        } catch (HttpClientErrorException exception) {

            log.warn(
                    "Credit rejected by Account Service: transactionId={}, status={}",
                    transaction.getId(),
                    exception.getStatusCode());

            /*
             * Source was already debited.
             * Attempt compensation.
             */

            try {

                log.warn(
                        "Starting compensation for transactionId={}",
                        transaction.getId());

                creditSourceAccount(
                        request.getSourceAccountId(),
                        request.getAmount(),
                        transaction.getId());

                log.info(
                        "Compensation completed or already processed: transactionId={}",
                        transaction.getId());

                return markTransactionAsFailed(
                        transaction,
                        "The recipient account could not be credited. The amount was returned to your source account.");

            } catch (Exception compensationException) {

                log.error(
                        "Compensation failed. Transaction remains PROCESSING: transactionId={}",
                        transaction.getId(),
                        compensationException);

                return transactionMapper.toResponse(
                        transaction);
            }
        }

        // ---------------------------------------------------------
        // 10. Move transaction to COMPLETED
        // ---------------------------------------------------------

        TransactionValidator.validateStatusTransition(
                transaction.getStatus(),
                TransactionStatus.COMPLETED);

        transaction.setStatus(
                TransactionStatus.COMPLETED);

        Transaction completedTransaction =
                transactionRepository.saveAndFlush(
                        transaction);

        log.info(
                "Transaction completed successfully: transactionId={}",
                transaction.getId());

        // ---------------------------------------------------------
        // 11. Publish audit event
        // ---------------------------------------------------------

        publishTransactionCompletedAuditEvent(
                completedTransaction);

        // ---------------------------------------------------------
        // 12. Publish notification events
        // ---------------------------------------------------------

        publishTransactionNotificationEvents(
                completedTransaction,
                validatedAccounts);

        return transactionMapper.toResponse(
                completedTransaction);
    }


@Override
@Transactional(readOnly = true)
public TransactionResponse getTransactionById(UUID transactionId) {

    log.debug("Fetching transaction: transactionId={}", transactionId);

    Transaction transaction = transactionRepository.findById(transactionId)
            .orElseThrow(() -> new TransactionNotFoundException(
                    TransactionConstants.TRANSACTION_NOT_FOUND_MESSAGE));

    // Identify the authenticated user's role.
    String role = customerAuthorizationService.getAuthenticatedRole();

    // Fetch account information for the transaction.
    AccountResponse sourceAccount =
            accountServiceClient.getAccountForTransaction(
                    transaction.getSourceAccountId());

    AccountResponse destinationAccount =
            accountServiceClient.getAccountForTransaction(
                    transaction.getDestinationAccountId());

    // ADMIN and OPERATOR can inspect system-wide transactions.
    if ("ADMIN".equals(role) || "OPERATOR".equals(role)) {

        log.info(
                "Privileged user accessed transaction details: role={}, transactionId={}",
                role,
                transactionId);

    }
    // CUSTOMER can only inspect transactions involving their accounts.
    else if ("CUSTOMER".equals(role)) {

        UUID authenticatedCustomerId =
                customerAuthorizationService.getAuthenticatedCustomerId();

        boolean ownsSourceAccount =
                authenticatedCustomerId.equals(sourceAccount.getCustomerId());

        boolean ownsDestinationAccount =
                authenticatedCustomerId.equals(destinationAccount.getCustomerId());

        if (!ownsSourceAccount && !ownsDestinationAccount) {
            throw new AccessDeniedException(
                    "You are not authorized to view this transaction");
        }

    } else {

        throw new AccessDeniedException(
                "You are not authorized to view transactions");
    }

    TransactionResponse response =
            transactionMapper.toResponse(transaction);

    response.setSourceCustomerId(sourceAccount.getCustomerId());
    response.setDestinationCustomerId(destinationAccount.getCustomerId());

    return response;
}

    @Override
    @Transactional(readOnly = true)
    public List<TransactionResponse> getAllTransactions() {

        log.debug("Fetching transactions for authenticated customer");

        List<UUID> accountIds =
                getAuthenticatedCustomerAccountIds();

        if (accountIds.isEmpty()) {
            return List.of();
        }

        Specification<Transaction> customerSpecification =
                (root, query, criteriaBuilder) ->
                        criteriaBuilder.or(
                                root.get("sourceAccountId").in(accountIds),
                                root.get("destinationAccountId").in(accountIds));

        return transactionRepository.findAll(customerSpecification)
                .stream()
                .map(transactionMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public TransactionResponse updateTransactionStatus(
            UUID transactionId,
            TransactionStatus status) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)
                || !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Authentication is required to update transaction status");
        }

        String role =
                jwtAuthentication.getToken().getClaimAsString("role");

        if (!"ADMIN".equals(role)) {
            throw new AccessDeniedException(
                    "Only administrators can update transaction status");
        }

        log.info(
                "Transaction status update requested: transactionId={}, newStatus={}",
                transactionId,
                status);

        Transaction transaction =
                transactionRepository.findById(transactionId)
                        .orElseThrow(() -> new TransactionNotFoundException(
                                TransactionConstants.TRANSACTION_NOT_FOUND_MESSAGE));

        TransactionStatus previousStatus =
                transaction.getStatus();

        TransactionValidator.validateStatusTransition(
                previousStatus,
                status);

        transaction.setStatus(status);

        Transaction updatedTransaction =
                transactionRepository.saveAndFlush(transaction);

        log.info(
                "Transaction status updated: transactionId={}, previousStatus={}, newStatus={}",
                transactionId,
                previousStatus,
                status);

        return transactionMapper.toResponse(updatedTransaction);
    }


@Override
@Transactional(readOnly = true)
public Page<TransactionResponse> getAllTransactions(
        int page,
        int size,
        String sortBy,
        String sortDirection,
        TransactionStatus status,
        TransactionType type,
        BigDecimal minAmount,
        BigDecimal maxAmount) {

    log.debug(
            "Fetching transactions: page={}, size={}, sortBy={}, sortDirection={}, status={}, type={}",
            page,
            size,
            sortBy,
            sortDirection,
            status,
            type);

    // 1. Validate request parameters
    TransactionValidator.validatePagination(page, size);
    TransactionValidator.validateSorting(sortBy, sortDirection);
    TransactionValidator.validateAmountRange(minAmount, maxAmount);

    // 2. Create pagination and sorting
    Pageable pageable;

    if (sortBy == null) {

        pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc(
                                TransactionConstants.DEFAULT_SORT_FIELD),
                        Sort.Order.asc(
                                TransactionConstants.DEFAULT_TIE_BREAKER_SORT_FIELD)));

    } else {

        Sort.Direction direction =
                Sort.Direction.fromString(sortDirection);

        pageable = PageRequest.of(
                page,
                size,
                Sort.by(direction, sortBy));
    }

    // 3. Identify authenticated user and role
    Authentication authentication =
            SecurityContextHolder.getContext().getAuthentication();

    if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)
            || !authentication.isAuthenticated()) {

        throw new AccessDeniedException(
                "Authentication is required to view transactions");
    }

    String role =
            jwtAuthentication.getToken().getClaimAsString("role");

    Specification<Transaction> specification;

    // 4. ADMIN can view all transactions
    if ("ADMIN".equals(role)) {

        log.info("Administrator requested all transactions");

        specification = (root, query, criteriaBuilder) ->
                criteriaBuilder.conjunction();

    }
    // 5. CUSTOMER can view only their own transactions
    else if ("CUSTOMER".equals(role)) {

        List<UUID> accountIds =
                getAuthenticatedCustomerAccountIds();

        if (accountIds.isEmpty()) {
            return Page.empty(pageable);
        }

        specification = (root, query, criteriaBuilder) ->
                criteriaBuilder.or(
                        root.get("sourceAccountId").in(accountIds),
                        root.get("destinationAccountId").in(accountIds));

    }
    // 6. Other roles cannot access this endpoint
    else {

        throw new AccessDeniedException(
                "You are not authorized to view transactions");
    }

    // 7. Apply optional filters
    if (status != null) {
        specification = specification.and(
                TransactionSpecification.hasStatus(status));
    }

    if (type != null) {
        specification = specification.and(
                TransactionSpecification.hasType(type));
    }

    if (minAmount != null) {
        specification = specification.and(
                TransactionSpecification.amountGreaterThanOrEqualTo(
                        minAmount));
    }

    if (maxAmount != null) {
        specification = specification.and(
                TransactionSpecification.amountLessThanOrEqualTo(
                        maxAmount));
    }

    // 8. Execute paginated query
    Page<Transaction> transactionPage =
            transactionRepository.findAll(specification, pageable);

    Map<UUID, UUID> customerIdsByAccountId = new java.util.HashMap<>();

    for (Transaction transaction : transactionPage.getContent()) {

        UUID sourceAccountId = transaction.getSourceAccountId();
        UUID destinationAccountId = transaction.getDestinationAccountId();

        if (!customerIdsByAccountId.containsKey(sourceAccountId)) {
            AccountResponse account =
                    accountServiceClient.getAccountForTransaction(sourceAccountId);

            customerIdsByAccountId.put(
                    sourceAccountId,
                    account.getCustomerId());
        }

        if (!customerIdsByAccountId.containsKey(destinationAccountId)) {
            AccountResponse account =
                    accountServiceClient.getAccountForTransaction(destinationAccountId);

            customerIdsByAccountId.put(
                    destinationAccountId,
                    account.getCustomerId());
        }
    }

    return transactionPage.map(transaction -> {

        TransactionResponse response =
                transactionMapper.toResponse(transaction);

        response.setSourceCustomerId(
                customerIdsByAccountId.get(transaction.getSourceAccountId()));

        response.setDestinationCustomerId(
                customerIdsByAccountId.get(transaction.getDestinationAccountId()));

        return response;
    });
}


    @Override
    public void validateAccounts(
            UUID sourceAccountId,
            UUID destinationAccountId,
            String transactionCurrency) {

        validateAndGetAccounts(
                sourceAccountId,
                destinationAccountId,
                transactionCurrency);
    }

    private ValidatedAccounts validateAndGetAccounts(
            UUID sourceAccountId,
            UUID destinationAccountId,
            String transactionCurrency) {

        log.debug(
                "Validating accounts: sourceAccountId={}, destinationAccountId={}",
                sourceAccountId,
                destinationAccountId);

        AccountResponse sourceAccount =
                accountServiceClient.getAccount(
                        sourceAccountId);

        AccountResponse destinationAccount =
                accountServiceClient.getAccountForTransaction(
                        destinationAccountId);

        TransactionValidator.validateAccountStatus(
                sourceAccount.getStatus());

        TransactionValidator.validateAccountStatus(
                destinationAccount.getStatus());

        TransactionValidator.validateAccountCurrency(
                sourceAccount.getCurrency(),
                transactionCurrency);

        TransactionValidator.validateAccountCurrency(
                destinationAccount.getCurrency(),
                transactionCurrency);

        log.debug(
                "Account validation completed successfully");

        return new ValidatedAccounts(
                sourceAccount,
                destinationAccount);
    }

    private AccountResponse debitSourceAccount(
            UUID sourceAccountId,
            BigDecimal amount,
            UUID operationId) {

        AccountAmountRequest request =
                new AccountAmountRequest(
                        amount,
                        operationId);

        return accountServiceClient.debitAccount(
                sourceAccountId,
                request);
    }

    private AccountResponse creditDestinationAccount(
            UUID destinationAccountId,
            BigDecimal amount,
            UUID operationId) {

        AccountAmountRequest request =
                new AccountAmountRequest(
                        amount,
                        operationId);

        return accountServiceClient.creditAccount(
                destinationAccountId,
                request);
    }

    private AccountResponse creditSourceAccount(
            UUID sourceAccountId,
            BigDecimal amount,
            UUID operationId) {

        AccountAmountRequest request =
                new AccountAmountRequest(
                        amount,
                        operationId);

        return accountServiceClient.creditAccount(
                sourceAccountId,
                request);
    }

    private TransactionResponse markTransactionAsFailed(
            Transaction transaction,
            String failureReason) {

        TransactionValidator.validateStatusTransition(
                transaction.getStatus(),
                TransactionStatus.FAILED);

        transaction.setStatus(TransactionStatus.FAILED);
        transaction.setFailureReason(failureReason);

        Transaction failedTransaction =
                transactionRepository.saveAndFlush(transaction);
        
        transactionFailureNotificationPublisher
        .publishFailureNotification(failedTransaction);
        log.info(
                "Transaction marked FAILED: transactionId={}, reason={}",
                transaction.getId(),
                failureReason);

        return transactionMapper.toResponse(failedTransaction);
    }

    private void publishTransactionNotificationEvents(
            Transaction transaction,
            ValidatedAccounts validatedAccounts) {

        publishNotificationEvent(
                transaction,
                validatedAccounts.sourceAccount().getCustomerId(),
                NotificationConstants.TRANSACTION_DEBITED);

        publishNotificationEvent(
                transaction,
                validatedAccounts.destinationAccount().getCustomerId(),
                NotificationConstants.TRANSACTION_CREDITED);

        log.info(
                "Transaction notification events submitted: transactionId={}",
                transaction.getId());
    }

    private void publishNotificationEvent(
            Transaction transaction,
            UUID customerId,
            String notificationType) {

        NotificationEvent notificationEvent =
                new NotificationEvent();

        notificationEvent.setEventId(
                UUID.randomUUID());

        notificationEvent.setNotificationType(
                notificationType);

        notificationEvent.setCustomerId(
                customerId);

        notificationEvent.setTransactionId(
                transaction.getId());

        notificationEvent.setAmount(
                transaction.getAmount());

        notificationEvent.setCurrency(
                transaction.getCurrency());

        notificationEvent.setTransactionType(
                transaction.getType().name());

        notificationEvent.setStatus(
                transaction.getStatus().name());

        notificationEvent.setTimestamp(
                Instant.now());

        notificationProducer.publishNotificationEvent(
                notificationEvent);
    }
    

@Override
@Transactional(readOnly = true)
public List<TransactionResponse> getRecentTransactionsByAccountIds(
        List<UUID> accountIds,
        int limit) {

    if (accountIds == null || accountIds.isEmpty()) {
        throw new IllegalArgumentException(
                "Account IDs must not be empty");
    }

    if (limit < 1 || limit > 10) {
        throw new IllegalArgumentException(
                "Limit must be between 1 and 10");
    }

    Map<UUID, AccountResponse> accountDetails =
            new java.util.HashMap<>();

    // Validate ownership of every requested account.
    for (UUID accountId : accountIds) {

        AccountResponse account =
                accountServiceClient.getAccount(accountId);

        customerAuthorizationService.validateCustomerOwnership(
                account.getCustomerId());

        accountDetails.put(accountId, account);
    }

    Pageable pageable =
            PageRequest.of(0, limit);

    List<Transaction> transactions =
            transactionRepository
                    .findBySourceAccountIdInOrDestinationAccountIdInOrderByCreatedAtDesc(
                            accountIds,
                            accountIds,
                            pageable);

    return transactions.stream()
            .map(transaction -> {

                AccountResponse sourceAccount =
                        accountDetails.computeIfAbsent(
                                transaction.getSourceAccountId(),
                                accountServiceClient::getAccountForTransaction);

                AccountResponse destinationAccount =
                        accountDetails.computeIfAbsent(
                                transaction.getDestinationAccountId(),
                                accountServiceClient::getAccountForTransaction);

                TransactionResponse response =
                        transactionMapper.toResponse(transaction);

                response.setSourceCustomerId(
                        sourceAccount.getCustomerId());

                response.setDestinationCustomerId(
                        destinationAccount.getCustomerId());

                return response;
            })
            .toList();
}

    
    private List<UUID> getAuthenticatedCustomerAccountIds() {

        UUID customerId =
                customerAuthorizationService.getAuthenticatedCustomerId();

        List<AccountResponse> accounts =
                accountServiceClient.getAccountsByCustomerId(customerId);

        if (accounts == null || accounts.isEmpty()) {
            return List.of();
        }

        return accounts.stream()
                .map(AccountResponse::getAccountId)
                .toList();
    }
    private void validateTransactionOwnership(Transaction transaction) {

        UUID customerId =
                customerAuthorizationService.getAuthenticatedCustomerId();

        AccountResponse sourceAccount =
                accountServiceClient.getAccount(
                        transaction.getSourceAccountId());

        AccountResponse destinationAccount =
                accountServiceClient.getAccount(
                        transaction.getDestinationAccountId());

        boolean ownsSourceAccount =
                customerId.equals(sourceAccount.getCustomerId());

        boolean ownsDestinationAccount =
                customerId.equals(destinationAccount.getCustomerId());

        if (!ownsSourceAccount && !ownsDestinationAccount) {
            throw new AccessDeniedException(
                    "You are not authorized to access this transaction");
        }
    }
    private void publishTransactionCompletedAuditEvent(
            Transaction transaction) {

        AuditEvent auditEvent = new AuditEvent();

        auditEvent.setEventId(
                UUID.randomUUID());

        auditEvent.setEventType(
                AuditConstants.TRANSACTION_COMPLETED_EVENT);

        auditEvent.setServiceName(
                AuditConstants.SERVICE_NAME);

        auditEvent.setAction(
                AuditConstants.TRANSACTION_COMPLETED_EVENT);

        auditEvent.setResourceType(
                AuditConstants.RESOURCE_TYPE);

        auditEvent.setResourceId(
                transaction.getId());

        auditEvent.setActorType(
                AuditConstants.ACTOR_TYPE_SYSTEM);

        auditEvent.setOutcome(
                AuditConstants.OUTCOME_SUCCESS);

        auditEvent.setTimestamp(
                Instant.now());

        auditEvent.setMetadata(
                Map.of(
                        AuditConstants.METADATA_TRANSACTION_TYPE,
                        transaction.getType().name(),
                        AuditConstants.METADATA_CURRENCY,
                        transaction.getCurrency()));

        auditKafkaProducer.publishAuditEvent(
                auditEvent);

        log.info(
                "Transaction completed audit event submitted: transactionId={}",
                transaction.getId());
    }
}