package com.bankflow.transaction.entity;

import com.bankflow.transaction.enums.TransactionStatus;
import com.bankflow.transaction.enums.TransactionType;
import com.bankflow.transaction.repository.TransactionRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:bankflowtest",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "JWT_SECRET=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
	    "bankflow.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE="
})
class TransactionOptimisticLockingTest {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @Transactional
    void shouldDetectOptimisticLockingConflict() {

        // Create transaction
        Transaction transaction = new Transaction();

        transaction.setSourceAccountId(UUID.randomUUID());
        transaction.setDestinationAccountId(UUID.randomUUID());
        transaction.setAmount(new BigDecimal("1000.00"));
        transaction.setCurrency("INR");
        transaction.setType(TransactionType.TRANSFER);
        transaction.setStatus(TransactionStatus.PENDING);
        transaction.setIdempotencyKey(UUID.randomUUID().toString());

        Transaction savedTransaction =
                transactionRepository.save(transaction);

        entityManager.flush();

        // Load transaction A
        Transaction transactionA =
                transactionRepository
                        .findById(savedTransaction.getId())
                        .orElseThrow();

        // Detach transaction A from persistence context
        entityManager.detach(transactionA);

        // Load transaction B
        Transaction transactionB =
                transactionRepository
                        .findById(savedTransaction.getId())
                        .orElseThrow();

        // B updates the transaction first
        transactionB.setStatus(TransactionStatus.COMPLETED);

        transactionRepository.save(transactionB);

        entityManager.flush();

        /*
         * Database now contains:
         *
         * Status  = COMPLETED
         * Version = 1
         *
         * But transactionA still contains:
         *
         * Status  = PENDING
         * Version = 0
         */

        // A tries to update using the stale version
        transactionA.setStatus(TransactionStatus.FAILED);

        assertThrows(
                ObjectOptimisticLockingFailureException.class,
                () -> {
                    transactionRepository.save(transactionA);
                    entityManager.flush();
                }
        );
    }
}