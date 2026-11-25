package com.bankflow.transaction.service;

import com.bankflow.transaction.entity.Transaction;
import com.bankflow.transaction.repository.TransactionRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IdempotencyService {

    private static final Logger log =
            LoggerFactory.getLogger(IdempotencyService.class);

    private final TransactionRepository transactionRepository;

    public IdempotencyService(
            TransactionRepository transactionRepository) {

        this.transactionRepository = transactionRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Transaction findExistingTransaction(
            String idempotencyKey) {

        log.debug(
                "Checking for existing transaction using idempotency key");

        Transaction transaction =
                transactionRepository
                        .findByIdempotencyKey(idempotencyKey)
                        .orElse(null);

        if (transaction != null) {

            log.info(
                    "Existing transaction found for idempotency request. transactionId={}",
                    transaction.getId());

        } else {

            log.debug(
                    "No existing transaction found for idempotency request");
        }

        return transaction;
    }
}