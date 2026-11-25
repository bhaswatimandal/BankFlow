package com.bankflow.customerissue.ai;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import com.bankflow.customerissue.service.TransactionOwnershipService;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransactionQueryServiceTest {

	@Mock
	private TransactionOwnershipService transactionOwnershipService;

	private TransactionQueryService transactionQueryService;

	@BeforeEach
	void setUp() {
	    transactionQueryService =
	            new TransactionQueryService(transactionOwnershipService);
	}

    @Test
    void shouldIdentifyTransactionStatusQuery() {
        assertTrue(transactionQueryService.isTransactionStatusQuery(
                "What is my transaction status?"
        ));
    }

    @Test
    void shouldIdentifyFailedPaymentQuery() {
        assertTrue(transactionQueryService.isTransactionStatusQuery(
                "My payment failed"
        ));
    }

    @Test
    void shouldIdentifyPendingTransactionQuery() {
        assertTrue(transactionQueryService.isTransactionStatusQuery(
                "transaction pending"
        ));
    }

    @Test
    void shouldNotIdentifyGeneralBankingQuestion() {
        assertFalse(transactionQueryService.isTransactionStatusQuery(
                "What is the difference between NEFT and RTGS?"
        ));
    }

    @Test
    void shouldReturnFalseForBlankMessage() {
        assertFalse(transactionQueryService.isTransactionStatusQuery(" "));
    }

    @Test
    void shouldReturnFalseForNullMessage() {
        assertFalse(transactionQueryService.isTransactionStatusQuery(null));
    }
}