package com.bankflow.transaction.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;

import com.bankflow.transaction.dto.TransactionRequest;
import com.bankflow.transaction.dto.TransactionResponse;
import com.bankflow.transaction.enums.TransactionStatus;
import com.bankflow.transaction.enums.TransactionType;

public interface TransactionService {

    TransactionResponse createTransaction(TransactionRequest request);
    
    TransactionResponse getTransactionById(UUID transactionId);
    
    List<TransactionResponse> getAllTransactions();
    void validateAccounts(
            UUID sourceAccountId,
            UUID destinationAccountId,String transactionCurrency);
    
    TransactionResponse updateTransactionStatus(UUID transactionId,TransactionStatus status);
    
    public Page<TransactionResponse> getAllTransactions(
            int page,
            int size,
            String sortBy,
            String sortDirection,
            TransactionStatus status,
            TransactionType type,
            BigDecimal minAmount,
            BigDecimal maxAmount);
    
    List<TransactionResponse> getRecentTransactionsByAccountIds(
            List<UUID> accountIds,
            int limit);
    }