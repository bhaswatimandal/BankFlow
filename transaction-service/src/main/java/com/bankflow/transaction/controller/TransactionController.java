package com.bankflow.transaction.controller;

import com.bankflow.transaction.dto.TransactionRequest;
import com.bankflow.transaction.dto.TransactionResponse;
import com.bankflow.transaction.dto.TransactionStatusRequest;
import com.bankflow.transaction.enums.TransactionStatus;
import com.bankflow.transaction.enums.TransactionType;
import com.bankflow.transaction.service.TransactionService;
import com.bankflow.transaction.utils.TransactionConstants;

import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(TransactionConstants.TRANSACTION_API_PATH)
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> createTransaction(
            @Valid @RequestBody TransactionRequest request) {

        TransactionResponse response =
                transactionService.createTransaction(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping(TransactionConstants.TRANSACTION_ID_PATH)
    public ResponseEntity<TransactionResponse> getTransactionById(
            @PathVariable UUID transactionId) {

        TransactionResponse response =
                transactionService.getTransactionById(transactionId);

        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<TransactionResponse>> getAllTransactions() {

        return ResponseEntity.ok(
                transactionService.getAllTransactions()
        );
    }

    @PutMapping(TransactionConstants.TRANSACTION_STATUS_PATH)
    public ResponseEntity<TransactionResponse> updateTransactionStatus(
            @PathVariable UUID transactionId,
            @Valid @RequestBody TransactionStatusRequest request) {

        TransactionResponse response =
                transactionService.updateTransactionStatus(
                        transactionId,
                        request.getStatus());

        return ResponseEntity.ok(response);
    }

    @GetMapping(params = {
            TransactionConstants.PAGE_PARAM,
            TransactionConstants.SIZE_PARAM
    })
    public ResponseEntity<Page<TransactionResponse>> getAllTransactions(
            @RequestParam(defaultValue = TransactionConstants.DEFAULT_PAGE)
            int page,

            @RequestParam(defaultValue = TransactionConstants.DEFAULT_PAGE_SIZE)
            int size,

            @RequestParam(required = false) String sortBy,

            @RequestParam(required = false) String sortDirection,
            @RequestParam(required = false) TransactionStatus status,
            @RequestParam(required = false)
            TransactionType type,@RequestParam(required = false)
            BigDecimal minAmount,
            @RequestParam(required = false)
            BigDecimal maxAmount) {

        return ResponseEntity.ok(
                transactionService.getAllTransactions(
                        page,
                        size,
                        sortBy,
                        sortDirection,status,type,minAmount,maxAmount)
        );
    }
    
    @GetMapping(TransactionConstants.RECENT_TRANSACTIONS_PATH)
    public ResponseEntity<List<TransactionResponse>> getRecentTransactions(
            @RequestParam(TransactionConstants.ACCOUNT_IDS_PARAM)
            List<UUID> accountIds,

            @RequestParam(
                    name = TransactionConstants.LIMIT_PARAM,
                    defaultValue = TransactionConstants.DEFAULT_RECENT_TRANSACTIONS_LIMIT)
            int limit) {

        List<TransactionResponse> transactions =
                transactionService.getRecentTransactionsByAccountIds(
                        accountIds,
                        limit);

        return ResponseEntity.ok(transactions);
    }
}