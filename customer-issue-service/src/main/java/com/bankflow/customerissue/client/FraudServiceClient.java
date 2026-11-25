package com.bankflow.customerissue.client;

import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.bankflow.customerissue.dto.FraudEvaluationResponse;
import com.bankflow.customerissue.exception.DownstreamServiceException;

@Component
public class FraudServiceClient {

    private static final Logger logger =
            LoggerFactory.getLogger(FraudServiceClient.class);

    private static final String FRAUD_EVALUATION_PATH =
            "/api/v1/fraud/transaction/{transactionId}";

    private final RestClient fraudRestClient;

    public FraudServiceClient(
            @Qualifier("fraudRestClient") RestClient fraudRestClient) {
        this.fraudRestClient = fraudRestClient;
    }

    public Optional<FraudEvaluationResponse> getEvaluationByTransactionId(
            UUID transactionId) {

        if (transactionId == null) {
            throw new IllegalArgumentException(
                    "Transaction ID must not be null");
        }

        try {
            logger.debug("Requesting fraud evaluation");

            FraudEvaluationResponse response = fraudRestClient.get()
                    .uri(FRAUD_EVALUATION_PATH, transactionId)
                    .retrieve()
                    .body(FraudEvaluationResponse.class);

            logger.debug("Fraud evaluation request completed");

            return Optional.ofNullable(response);

        } catch (RestClientResponseException exception) {

            if (exception.getStatusCode().equals(HttpStatus.NOT_FOUND)) {
                logger.debug("No fraud evaluation found");
                return Optional.empty();
            }

            logger.error(
                    "Fraud Service returned HTTP status {}",
                    exception.getStatusCode().value());

            throw new DownstreamServiceException(
                    "Fraud Service returned an error",
                    exception);

        } catch (ResourceAccessException exception) {

            logger.error("Fraud Service is unavailable or timed out");

            throw new DownstreamServiceException(
                    "Fraud Service is temporarily unavailable",
                    exception);

        } catch (RestClientException exception) {

            logger.error("Failed to communicate with Fraud Service");

            throw new DownstreamServiceException(
                    "Unable to retrieve fraud evaluation",
                    exception);
        }
    }
}