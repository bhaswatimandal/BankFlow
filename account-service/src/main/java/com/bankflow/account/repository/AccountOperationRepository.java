package com.bankflow.account.repository;

import com.bankflow.account.entity.AccountOperation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AccountOperationRepository
        extends JpaRepository<AccountOperation, UUID> {

    Optional<AccountOperation> findByAccountIdAndOperationIdAndOperationType(
            UUID accountId,
            UUID operationId,
            String operationType);
}