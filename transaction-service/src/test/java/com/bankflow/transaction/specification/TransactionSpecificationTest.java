package com.bankflow.transaction.specification;

import com.bankflow.transaction.entity.Transaction;
import com.bankflow.transaction.enums.TransactionStatus;
import com.bankflow.transaction.enums.TransactionType;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TransactionSpecificationTest {

    @Test
    void testHasStatus() {

        Root<Transaction> root =
                mock(Root.class);

        CriteriaBuilder criteriaBuilder =
                mock(CriteriaBuilder.class);

        Path<TransactionStatus> statusPath =
                mock(Path.class);

        Predicate predicate =
                mock(Predicate.class);

        when(root.<TransactionStatus>get("status"))
                .thenReturn(statusPath);

        when(criteriaBuilder.equal(
                statusPath,
                TransactionStatus.PENDING))
                .thenReturn(predicate);

        Predicate result =
                TransactionSpecification
                        .hasStatus(TransactionStatus.PENDING)
                        .toPredicate(
                                root,
                                null,
                                criteriaBuilder);

        assertEquals(
                predicate,
                result);
    }

    @Test
    void testHasType() {

        Root<Transaction> root =
                mock(Root.class);

        CriteriaBuilder criteriaBuilder =
                mock(CriteriaBuilder.class);

        Path<TransactionType> typePath =
                mock(Path.class);

        Predicate predicate =
                mock(Predicate.class);

        when(root.<TransactionType>get("type"))
                .thenReturn(typePath);

        when(criteriaBuilder.equal(
                typePath,
                TransactionType.TRANSFER))
                .thenReturn(predicate);

        Predicate result =
                TransactionSpecification
                        .hasType(TransactionType.TRANSFER)
                        .toPredicate(
                                root,
                                null,
                                criteriaBuilder);

        assertEquals(
                predicate,
                result);
    }

    @Test
    void testAmountGreaterThanOrEqualTo() {

        Root<Transaction> root =
                mock(Root.class);

        CriteriaBuilder criteriaBuilder =
                mock(CriteriaBuilder.class);

        Path<BigDecimal> amountPath =
                mock(Path.class);

        Predicate predicate =
                mock(Predicate.class);

        BigDecimal minAmount =
                new BigDecimal("1000.00");

        when(root.<BigDecimal>get("amount"))
                .thenReturn(amountPath);

        when(criteriaBuilder.greaterThanOrEqualTo(
                amountPath,
                minAmount))
                .thenReturn(predicate);

        Predicate result =
                TransactionSpecification
                        .amountGreaterThanOrEqualTo(minAmount)
                        .toPredicate(
                                root,
                                
                                null,
                                criteriaBuilder);

        assertEquals(
                predicate,
                result);
    }

    @Test
    void testAmountLessThanOrEqualTo() {

        Root<Transaction> root =
                mock(Root.class);

        CriteriaBuilder criteriaBuilder =
                mock(CriteriaBuilder.class);

        Path<BigDecimal> amountPath =
                mock(Path.class);

        Predicate predicate =
                mock(Predicate.class);

        BigDecimal maxAmount =
                new BigDecimal("5000.00");

        when(root.<BigDecimal>get("amount"))
                .thenReturn(amountPath);

        when(criteriaBuilder.lessThanOrEqualTo(
                amountPath,
                maxAmount))
                .thenReturn(predicate);

        Predicate result =
                TransactionSpecification
                        .amountLessThanOrEqualTo(maxAmount)
                        .toPredicate(
                                root,
                                null,
                                criteriaBuilder);

        assertEquals(
                predicate,
                result);
    }
}