package com.bankflow.customerissue.repository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bankflow.customerissue.entity.CustomerIssue;
import com.bankflow.customerissue.enums.IssueCategory;
import com.bankflow.customerissue.enums.IssueStatus;

@Repository
public interface CustomerIssueRepository
        extends JpaRepository<CustomerIssue, UUID> {

    Page<CustomerIssue> findByCustomerId(
            UUID customerId, Pageable pageable);

    Optional<CustomerIssue> findByIssueIdAndCustomerId(
            UUID issueId, UUID customerId);
    
    boolean existsByCustomerIdAndTransactionIdAndCategoryAndStatusIn(
            UUID customerId,
            UUID transactionId,
            IssueCategory category,
            Collection<IssueStatus> statuses
    );
}