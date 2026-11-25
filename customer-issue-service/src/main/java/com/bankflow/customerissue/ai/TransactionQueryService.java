package com.bankflow.customerissue.ai;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.bankflow.customerissue.dto.TransactionLookupResponse;
import com.bankflow.customerissue.service.TransactionOwnershipService;

@Service
public class TransactionQueryService {

    private final TransactionOwnershipService transactionOwnershipService;

    public TransactionQueryService(
            TransactionOwnershipService transactionOwnershipService) {
        this.transactionOwnershipService = transactionOwnershipService;
    }
    public boolean isTransactionStatusQuery(String message) {

        if (message == null || message.isBlank()) {
            return false;
        }

        String normalizedMessage =
                message.toLowerCase(Locale.ROOT)
                        .replaceAll("[^a-z0-9\\s]", " ")
                        .replaceAll("\\s+", " ")
                        .trim();

        return normalizedMessage.contains("transaction status")
                || normalizedMessage.contains("payment status")
                || normalizedMessage.contains("pending transaction")
                || normalizedMessage.contains("failed transaction")
                || normalizedMessage.contains("payment failed")
                || normalizedMessage.contains("money deducted")
                || normalizedMessage.contains("transaction pending")
                || normalizedMessage.contains("transaction is pending")
                || normalizedMessage.contains("recent transaction")
                || normalizedMessage.contains("last transaction")
                || normalizedMessage.contains("latest transaction")
                || normalizedMessage.contains("transaction history")
                || normalizedMessage.contains("payment history")
                || normalizedMessage.contains("my transactions")
                || normalizedMessage.contains("show transaction")
                || normalizedMessage.contains("transaction details")
                || normalizedMessage.contains("details of my transaction")
                || normalizedMessage.contains("details of my last")
                || normalizedMessage.contains("payment details")
                || normalizedMessage.contains("payment not received")
                || normalizedMessage.contains("recipient did not receive")
                || normalizedMessage.contains("recipient has not received")
                || normalizedMessage.contains("amount deducted")
                || normalizedMessage.contains("amount debited")
                || normalizedMessage.contains("debited from my account")
                || normalizedMessage.contains("failed payment")
                || normalizedMessage.contains("refund status")
                || normalizedMessage.contains("where is my money")
                || normalizedMessage.contains("money not received")
                || normalizedMessage.contains("money not credited")
                || normalizedMessage.contains("last transaction")
                || normalizedMessage.contains("latest transaction")
                || normalizedMessage.contains("details of my last transaction")
                || normalizedMessage.contains("details of my transaction");
    }
    public TransactionLookupResponse getAuthorizedTransaction(
            UUID customerId, UUID transactionId) {

        return transactionOwnershipService.getAuthorizedTransaction(
                customerId, transactionId);
    }

    public List<TransactionLookupResponse> getRecentAuthorizedTransactions(
            UUID customerId, int limit) {

        return transactionOwnershipService.getRecentAuthorizedTransactions(
                customerId, limit);
    }
}