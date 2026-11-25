package com.bankflow.transaction.entity;

import com.bankflow.transaction.enums.TransactionStatus;
import com.bankflow.transaction.enums.TransactionType;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TransactionTest {

    @Test
    void testTransactionGettersAndSetters() {

        UUID sourceAccountId =
                UUID.fromString(
                        "550e8400-e29b-41d4-a716-446655440001");

        UUID destinationAccountId =
                UUID.fromString(
                        "550e8400-e29b-41d4-a716-446655440002");

        BigDecimal amount =
                new BigDecimal("1000.00");

        Transaction transaction =
                new Transaction();

        transaction.setSourceAccountId(sourceAccountId);
        transaction.setDestinationAccountId(destinationAccountId);
        transaction.setAmount(amount);
        transaction.setCurrency("INR");
        transaction.setType(TransactionType.TRANSFER);
        transaction.setStatus(TransactionStatus.PENDING);
        transaction.setIdempotencyKey("TXN-TEST-001");

        assertNull(transaction.getId());

        assertEquals(
                sourceAccountId,
                transaction.getSourceAccountId());

        assertEquals(
                destinationAccountId,
                transaction.getDestinationAccountId());

        assertEquals(
                amount,
                transaction.getAmount());

        assertEquals(
                "INR",
                transaction.getCurrency());

        assertEquals(
                TransactionType.TRANSFER,
                transaction.getType());

        assertEquals(
                TransactionStatus.PENDING,
                transaction.getStatus());

        assertEquals(
                "TXN-TEST-001",
                transaction.getIdempotencyKey());
    }

    @Test
    void testOnCreateSetsCreatedAtAndUpdatedAt() {

        Transaction transaction =
                new Transaction();

        assertNull(transaction.getCreatedAt());
        assertNull(transaction.getUpdatedAt());

        transaction.onCreate();

        assertNotNull(transaction.getCreatedAt());
        assertNotNull(transaction.getUpdatedAt());

        assertEquals(
                transaction.getCreatedAt(),
                transaction.getUpdatedAt());
    }

    @Test
    void testOnUpdateUpdatesUpdatedAt() throws InterruptedException {

        Transaction transaction =
                new Transaction();

        transaction.onCreate();

        Instant originalUpdatedAt =
                transaction.getUpdatedAt();

        Thread.sleep(10);

        transaction.onUpdate();

        assertNotNull(transaction.getUpdatedAt());

        assertTrue(
                transaction.getUpdatedAt()
                        .isAfter(originalUpdatedAt));
    }
}