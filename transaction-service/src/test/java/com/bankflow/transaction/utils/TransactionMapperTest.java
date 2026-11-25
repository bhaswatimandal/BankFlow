package com.bankflow.transaction.utils;

import com.bankflow.transaction.dto.TransactionResponse;
import com.bankflow.transaction.entity.Transaction;
import com.bankflow.transaction.enums.TransactionStatus;
import com.bankflow.transaction.enums.TransactionType;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class TransactionMapperTest {

    private final TransactionMapper transactionMapper =
            new TransactionMapper();

    @Test
    void testToResponse() {

        UUID transactionId =
                UUID.fromString(
                        "550e8400-e29b-41d4-a716-446655440001");

        UUID sourceAccountId =
                UUID.fromString(
                        "550e8400-e29b-41d4-a716-446655440002");

        UUID destinationAccountId =
                UUID.fromString(
                        "550e8400-e29b-41d4-a716-446655440003");

        BigDecimal amount =
                new BigDecimal("1000.00");

        Instant createdAt =
                Instant.now();

        Transaction transaction =
                new Transaction();

        transaction.setSourceAccountId(sourceAccountId);
        transaction.setDestinationAccountId(destinationAccountId);
        transaction.setAmount(amount);
        transaction.setCurrency("INR");
        transaction.setType(TransactionType.TRANSFER);
        transaction.setStatus(TransactionStatus.PENDING);
        transaction.setIdempotencyKey("TXN-MAPPER-001");

        // Transaction ID has no setter in your entity,
        // so we don't test transactionId mapping here.
        // It will be covered through integration/JPA testing.

        // createdAt also has no setter in your entity.
        // It is normally populated by @PrePersist.

        TransactionResponse response =
                transactionMapper.toResponse(transaction);

        assertNotNull(response);

        assertEquals(
                sourceAccountId,
                response.getSourceAccountId());

        assertEquals(
                destinationAccountId,
                response.getDestinationAccountId());

        assertEquals(
                amount,
                response.getAmount());

        assertEquals(
                "INR",
                response.getCurrency());

        assertEquals(
                TransactionType.TRANSFER,
                response.getType());

        assertEquals(
                TransactionStatus.PENDING,
                response.getStatus());
    }
}