package com.bankflow.transaction.repository;

import com.bankflow.transaction.entity.Transaction;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository
        extends JpaRepository<Transaction, UUID>,
                JpaSpecificationExecutor<Transaction> {

    Optional<Transaction> findByIdempotencyKey(
            String idempotencyKey);


@Query(value = """
        SELECT *
        FROM transactions
        WHERE status = :status
          AND TIMESTAMPDIFF(
                SECOND,
                updated_at,
                CURRENT_TIMESTAMP(6)
              ) >= :staleAfterSeconds
        """,
        nativeQuery = true)
List<Transaction> findStaleTransactions(
        @Param("status") String status,
        @Param("staleAfterSeconds") long staleAfterSeconds);

    
    List<Transaction> findBySourceAccountIdInOrDestinationAccountIdInOrderByCreatedAtDesc(
            List<UUID> sourceAccountIds,
            List<UUID> destinationAccountIds,
            Pageable pageable);
}