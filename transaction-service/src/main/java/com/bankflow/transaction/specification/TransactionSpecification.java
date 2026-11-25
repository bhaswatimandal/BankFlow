package com.bankflow.transaction.specification;

import com.bankflow.transaction.entity.Transaction;
import com.bankflow.transaction.enums.TransactionStatus;
import com.bankflow.transaction.enums.TransactionType;

import java.math.BigDecimal;

import org.springframework.data.jpa.domain.Specification;

public class TransactionSpecification {

	public static Specification<Transaction> hasStatus(
	        TransactionStatus status) {

	    return (root, query, criteriaBuilder) ->
	            criteriaBuilder.equal(
	                    root.get("status"),
	                    status);
	}
    public static Specification<Transaction> amountGreaterThanOrEqualTo(
            BigDecimal minAmount) {

        return (root, query, criteriaBuilder) ->
                criteriaBuilder.greaterThanOrEqualTo(
                        root.get("amount"),
                        minAmount);
    }
    public static Specification<Transaction> amountLessThanOrEqualTo(
            BigDecimal maxAmount) {

        return (root, query, criteriaBuilder) ->
                criteriaBuilder.lessThanOrEqualTo(
                        root.get("amount"),
                        maxAmount);
    }
    public static Specification<Transaction> hasType(
            TransactionType type) {

        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(
                        root.get("type"),
                        type);
    }
}