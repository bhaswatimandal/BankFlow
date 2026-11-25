package com.bankflow.gateway.security;

import com.bankflow.gateway.constants.GatewayConstants;
import com.bankflow.gateway.dto.GatewayErrorResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.security.web.server.authorization.ServerAccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.core.io.buffer.DataBuffer;

import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Component
public class GatewaySecurityErrorHandler implements
        ServerAuthenticationEntryPoint, ServerAccessDeniedHandler {

	private final ObjectMapper objectMapper = new ObjectMapper()
	        .registerModule(new JavaTimeModule())
	        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    @Override
    public Mono<Void> commence(
            ServerWebExchange exchange,
            AuthenticationException exception) {

        return writeErrorResponse(
                exchange,
                HttpStatus.UNAUTHORIZED,
                "Unauthorized",
                "Authentication is required or the token is invalid"
        );
    }

    @Override
    public Mono<Void> handle(
            ServerWebExchange exchange,
            AccessDeniedException exception) {

        return writeErrorResponse(
                exchange,
                HttpStatus.FORBIDDEN,
                "Forbidden",
                "You do not have permission to access this resource"
        );
    }

    private Mono<Void> writeErrorResponse(
            ServerWebExchange exchange,
            HttpStatus status,
            String error,
            String message) {

        var response = exchange.getResponse();

        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String correlationId = exchange.getRequest()
                .getHeaders()
                .getFirst(GatewayConstants.CORRELATION_ID_HEADER);

        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        response.getHeaders().set(
                GatewayConstants.CORRELATION_ID_HEADER,
                correlationId
        );

        GatewayErrorResponse errorResponse = new GatewayErrorResponse(
                Instant.now(),
                status.value(),
                error,
                message,
                exchange.getRequest().getURI().getPath(),
                correlationId
        );

        try {
            byte[] body = objectMapper.writeValueAsBytes(errorResponse);
            DataBuffer buffer = response.bufferFactory().wrap(body);

            return response.writeWith(Mono.just(buffer));

        } catch (JsonProcessingException exception) {
            return response.setComplete();
        }
    }
}