package com.bankflow.customerissue.client;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.bankflow.customerissue.dto.TransactionLookupResponse;
import com.bankflow.customerissue.exception.TransactionServiceException;
import com.bankflow.customerissue.utils.CustomerIssueConstants;

@Component
public class TransactionServiceClient {

    private static final Logger logger =
            LoggerFactory.getLogger(TransactionServiceClient.class);

    

    private final RestClient transactionRestClient;

    public TransactionServiceClient(
            @Qualifier("transactionRestClient") RestClient transactionRestClient) {
        this.transactionRestClient = transactionRestClient;
    }
    
    public TransactionLookupResponse getTransactionById(
            UUID transactionId) {

        if (transactionId == null) {
            throw new IllegalArgumentException(
                    "Transaction ID cannot be null");
        }

        try {
            logger.debug("Requesting transaction details");

            TransactionLookupResponse response =
                    transactionRestClient.get()
                            .uri(CustomerIssueConstants.TRANSACTION_BY_ID_PATH, transactionId)
                            .retrieve()
                            .body(TransactionLookupResponse.class);

            if (response == null) {
                throw new TransactionServiceException(
                        "Transaction Service returned an empty response");
            }

            logger.debug("Transaction details retrieved successfully");

            return response;

        } catch (RestClientResponseException exception) {

            int statusCode = exception.getStatusCode().value();

            if (statusCode == 404) {
                logger.warn("Transaction lookup returned HTTP 404");

                throw new TransactionServiceException(
                        "Transaction not found or unavailable",
                        exception);
            }

            logger.error(
                    "Transaction Service returned HTTP status {}",
                    statusCode);

            throw new TransactionServiceException(
                    "Transaction Service returned an error",
                    exception);

        } catch (ResourceAccessException exception) {

            logger.error("Transaction Service is unavailable");

            throw new TransactionServiceException(
                    "Transaction Service is temporarily unavailable",
                    exception);
        }
    }
    
    public List<TransactionLookupResponse> getRecentTransactions(
            List<UUID> accountIds,
            int limit) {

        if (accountIds == null || accountIds.isEmpty()) {
            throw new IllegalArgumentException(
                    "Account IDs cannot be empty");
        }

        if (limit < 1 || limit > 10) {
            throw new IllegalArgumentException(
                    "Limit must be between 1 and 10");
        }

        try {
            logger.debug("Requesting recent transactions");

            List<TransactionLookupResponse> response =
                    transactionRestClient.get()
                            .uri(uriBuilder -> {
                                var builder = uriBuilder
                                        .path(CustomerIssueConstants.RECENT_TRANSACTIONS_PATH);

                                accountIds.forEach(accountId ->
                                        builder.queryParam(
                                        		CustomerIssueConstants.ACCOUNT_IDS_PARAM,
                                                accountId));

                                return builder
                                        .queryParam(CustomerIssueConstants.LIMIT_PARAM, limit)
                                        .build();
                            })
                            .retrieve()
                            .body(new ParameterizedTypeReference<
                                    List<TransactionLookupResponse>>() {});

            if (response == null) {
                throw new TransactionServiceException(
                        "Transaction Service returned an empty response");
            }

            logger.debug("Recent transactions retrieved successfully");

            return response;

        } catch (RestClientResponseException exception) {

            logger.error(
                    "Transaction Service returned HTTP status {}",
                    exception.getStatusCode().value());

            throw new TransactionServiceException(
                    "Unable to retrieve recent transactions",
                    exception);

        } catch (ResourceAccessException exception) {

            logger.error("Transaction Service is unavailable");

            throw new TransactionServiceException(
                    "Transaction Service is temporarily unavailable",
                    exception);
        }
    }
}