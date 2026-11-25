package com.bankflow.gateway.exception;

import com.bankflow.gateway.constants.GatewayConstants;
import com.bankflow.gateway.dto.GatewayErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;

import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.net.UnknownHostException;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeoutException;

@Component
@Order(-2)
public class GatewayGlobalExceptionHandler implements WebExceptionHandler {

	private final ObjectMapper objectMapper = new ObjectMapper()
	        .registerModule(new JavaTimeModule())
	        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Override
    public Mono<Void> handle(
            ServerWebExchange exchange,
            Throwable exception) {

        HttpStatus status = determineStatus(exception);

        String correlationId = exchange.getRequest()
                .getHeaders()
                .getFirst(GatewayConstants.CORRELATION_ID_HEADER);

        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        String message = switch (status) {
            case SERVICE_UNAVAILABLE ->
                    "Downstream service is unavailable";
            case GATEWAY_TIMEOUT ->
                    "Downstream service request timed out";
            default ->
                    "An unexpected gateway error occurred";
        };

        GatewayErrorResponse errorResponse = new GatewayErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                exchange.getRequest().getURI().getPath(),
                correlationId
        );

        var response = exchange.getResponse();

        if (response.isCommitted()) {
            return Mono.error(exception);
        }

        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.getHeaders().set(
                GatewayConstants.CORRELATION_ID_HEADER,
                correlationId
        );

        try {
            byte[] body = objectMapper.writeValueAsBytes(errorResponse);
            DataBuffer buffer = response.bufferFactory().wrap(body);

            return response.writeWith(Mono.just(buffer));

        } catch (Exception ex) {
            return Mono.error(ex);
        }
    }

    private HttpStatus determineStatus(Throwable exception) {

        Throwable current = exception;

        while (current != null) {

            if (current instanceof ResponseStatusException responseException) {

                HttpStatus resolvedStatus =
                        HttpStatus.resolve(responseException.getStatusCode().value());

                if (resolvedStatus != null) {
                    return resolvedStatus;
                }
            }

            if (current instanceof TimeoutException) {
                return HttpStatus.GATEWAY_TIMEOUT;
            }

            if (current instanceof ConnectException
                    || current instanceof UnknownHostException) {
                return HttpStatus.SERVICE_UNAVAILABLE;
            }

            current = current.getCause();
        }

        return HttpStatus.BAD_GATEWAY;
    }
}