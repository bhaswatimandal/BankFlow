package com.bankflow.customerissue.client;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.bankflow.customerissue.exception.DownstreamServiceException;

@Component
public class AccountServiceClient {

    private static final Logger logger =
            LoggerFactory.getLogger(AccountServiceClient.class);

    private static final String ACCOUNTS_BY_CUSTOMER_PATH =
            "/api/v1/accounts/customer/{customerId}";

    private final RestClient accountRestClient;

    public AccountServiceClient(
            @Qualifier("accountRestClient") RestClient accountRestClient) {
        this.accountRestClient = accountRestClient;
    }

    public List<AccountLookupResponse> getAccountsByCustomerId(
            UUID customerId) {

        if (customerId == null) {
            throw new IllegalArgumentException(
                    "Customer ID cannot be null");
        }

        try {
            var authentication =
                    SecurityContextHolder.getContext().getAuthentication();

            if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)
                    || !authentication.isAuthenticated()) {

                throw new IllegalStateException(
                        "Authenticated JWT is unavailable");
            }

            String token = jwtAuthentication.getToken().getTokenValue();

            List<AccountLookupResponse> response =
                    accountRestClient.get()
                            .uri(ACCOUNTS_BY_CUSTOMER_PATH, customerId)
                            .header(
                                    HttpHeaders.AUTHORIZATION,
                                    "Bearer " + token)
                            .accept(MediaType.APPLICATION_JSON)
                            .retrieve()
                            .body(new ParameterizedTypeReference<
                                    List<AccountLookupResponse>>() {});

            if (response == null) {
                throw new DownstreamServiceException(
                        "Account Service returned an empty response");
            }

            return response;

        } catch (RestClientResponseException exception) {

            logger.error(
                    "Account Service returned HTTP status {}",
                    exception.getStatusCode().value());

            throw new DownstreamServiceException(
                    "Account Service returned an error",
                    exception);

        } catch (ResourceAccessException exception) {

            logger.error("Account Service is unavailable or timed out");

            throw new DownstreamServiceException(
                    "Account Service is temporarily unavailable",
                    exception);

        } catch (RestClientException exception) {

            logger.error("Failed to communicate with Account Service");

            throw new DownstreamServiceException(
                    "Unable to retrieve account information",
                    exception);
        }
    }

    public static class AccountLookupResponse {

        private UUID accountId;
        private UUID customerId;
        private BigDecimal balance;
        private String currency;
        private String status;

        public UUID getAccountId() {
            return accountId;
        }

        public void setAccountId(UUID accountId) {
            this.accountId = accountId;
        }

        public UUID getCustomerId() {
            return customerId;
        }

        public void setCustomerId(UUID customerId) {
            this.customerId = customerId;
        }

        public BigDecimal getBalance() {
            return balance;
        }

        public void setBalance(BigDecimal balance) {
            this.balance = balance;
        }

        public String getCurrency() {
            return currency;
        }

        public void setCurrency(String currency) {
            this.currency = currency;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }
    }
}