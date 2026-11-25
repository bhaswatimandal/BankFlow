package com.bankflow.transaction.controller;

import com.bankflow.transaction.dto.TransactionRequest;
import com.bankflow.transaction.dto.TransactionResponse;
import com.bankflow.transaction.dto.TransactionStatusRequest;
import com.bankflow.transaction.enums.TransactionStatus;
import com.bankflow.transaction.enums.TransactionType;
import com.bankflow.transaction.service.TransactionService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;

import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import static org.mockito.ArgumentMatchers.eq;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionControllerTest {

    @Mock
    private TransactionService transactionService;

    @InjectMocks
    private TransactionController transactionController;


    @Test
    void testCreateTransaction() {

        TransactionRequest request =
                createRequest();

        TransactionResponse response =
                createResponse();

        when(transactionService.createTransaction(request))
                .thenReturn(response);

        ResponseEntity<TransactionResponse> result =
                transactionController.createTransaction(
                        request);

        assertNotNull(result);

        assertEquals(
                HttpStatus.CREATED,
                result.getStatusCode());

        assertEquals(
                response,
                result.getBody());

        verify(transactionService)
                .createTransaction(request);
    }


    @Test
    void testGetTransactionById() {

        UUID transactionId =
                UUID.randomUUID();

        TransactionResponse response =
                createResponse();

        when(transactionService.getTransactionById(
                transactionId))
                .thenReturn(response);

        ResponseEntity<TransactionResponse> result =
                transactionController.getTransactionById(
                        transactionId);

        assertNotNull(result);

        assertEquals(
                HttpStatus.OK,
                result.getStatusCode());

        assertEquals(
                response,
                result.getBody());

        verify(transactionService)
                .getTransactionById(transactionId);
    }


    @Test
    void testGetAllTransactions() {

        List<TransactionResponse> transactions =
                List.of(
                        createResponse(),
                        createResponse());

        when(transactionService.getAllTransactions())
                .thenReturn(transactions);

        ResponseEntity<List<TransactionResponse>> result =
                transactionController.getAllTransactions();

        assertNotNull(result);

        assertEquals(
                HttpStatus.OK,
                result.getStatusCode());

        assertEquals(
                transactions,
                result.getBody());

        verify(transactionService)
                .getAllTransactions();
    }


    @Test
    void testUpdateTransactionStatus() {

        UUID transactionId =
                UUID.randomUUID();

        TransactionStatusRequest request =
                new TransactionStatusRequest();

        request.setStatus(
                TransactionStatus.COMPLETED);

        TransactionResponse response =
                createResponse();

        when(transactionService.updateTransactionStatus(
                transactionId,
                TransactionStatus.COMPLETED))
                .thenReturn(response);

        ResponseEntity<TransactionResponse> result =
                transactionController.updateTransactionStatus(
                        transactionId,
                        request);

        assertNotNull(result);

        assertEquals(
                HttpStatus.OK,
                result.getStatusCode());

        assertEquals(
                response,
                result.getBody());

        verify(transactionService)
                .updateTransactionStatus(
                        transactionId,
                        TransactionStatus.COMPLETED);
    }


    @Test
    void testGetAllTransactionsWithPagination() {

        Page<TransactionResponse> page =
                new PageImpl<>(
                        List.of(createResponse()));

        when(transactionService.getAllTransactions(
                0,
                10,
                "amount",
                "asc",
                TransactionStatus.PENDING,
                TransactionType.TRANSFER,
                new BigDecimal("100.00"),
                new BigDecimal("5000.00")))
                .thenReturn(page);

        ResponseEntity<Page<TransactionResponse>> result =
                transactionController.getAllTransactions(
                        0,
                        10,
                        "amount",
                        "asc",
                        TransactionStatus.PENDING,
                        TransactionType.TRANSFER,
                        new BigDecimal("100.00"),
                        new BigDecimal("5000.00"));

        assertNotNull(result);

        assertEquals(
                HttpStatus.OK,
                result.getStatusCode());

        assertEquals(
                page,
                result.getBody());

        verify(transactionService)
                .getAllTransactions(
                        0,
                        10,
                        "amount",
                        "asc",
                        TransactionStatus.PENDING,
                        TransactionType.TRANSFER,
                        new BigDecimal("100.00"),
                        new BigDecimal("5000.00"));
    }


    @Test
    void testGetAllTransactionsWithPaginationWithoutFilters() {

        Page<TransactionResponse> page =
                new PageImpl<>(
                        List.of(createResponse()));

        when(transactionService.getAllTransactions(
                eq(0),
                eq(10),
                eq(null),
                eq(null),
                eq(null),
                eq(null),
                eq(null),
                eq(null)))
                .thenReturn(page);

        ResponseEntity<Page<TransactionResponse>> result =
                transactionController.getAllTransactions(
                        0,
                        10,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null);

        assertNotNull(result);

        assertEquals(
                HttpStatus.OK,
                result.getStatusCode());

        assertEquals(
                page,
                result.getBody());

        verify(transactionService)
                .getAllTransactions(
                        0,
                        10,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null);
    }


    private TransactionRequest createRequest() {

        TransactionRequest request =
                new TransactionRequest();

        request.setSourceAccountId(
                UUID.randomUUID());

        request.setDestinationAccountId(
                UUID.randomUUID());

        request.setAmount(
                new BigDecimal("1000.00"));

        request.setCurrency("INR");

        request.setType(
                TransactionType.TRANSFER);

        request.setIdempotencyKey(
                "CTRL-TEST-001");

        return request;
    }


    private TransactionResponse createResponse() {

        TransactionResponse response =
                new TransactionResponse();

        response.setTransactionId(
                UUID.randomUUID());

        response.setSourceAccountId(
                UUID.randomUUID());

        response.setDestinationAccountId(
                UUID.randomUUID());

        response.setAmount(
                new BigDecimal("1000.00"));

        response.setCurrency("INR");

        response.setType(
                TransactionType.TRANSFER);

        response.setStatus(
                TransactionStatus.PENDING);

        return response;
    }
}