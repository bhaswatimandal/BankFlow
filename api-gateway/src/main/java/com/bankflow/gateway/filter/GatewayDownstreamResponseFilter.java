
package com.bankflow.gateway.filter;

import com.bankflow.gateway.constants.GatewayConstants;
import com.bankflow.gateway.dto.GatewayErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Component
public class GatewayDownstreamResponseFilter implements GlobalFilter, Ordered {

	private final ObjectMapper objectMapper = new ObjectMapper()
	        .registerModule(new JavaTimeModule())
	        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain) {

        ServerHttpResponseDecorator decoratedResponse =
                new ServerHttpResponseDecorator(exchange.getResponse()) {
        	
        	@Override
        	public Mono<Void> setComplete() {

        	    HttpStatusCode status = getStatusCode();

        	    if (status == null ||
        	            status.value() != HttpStatus.TOO_MANY_REQUESTS.value()) {
        	        return super.setComplete();
        	    }

        	    String correlationId = exchange.getRequest()
        	            .getHeaders()
        	            .getFirst(GatewayConstants.CORRELATION_ID_HEADER);

        	    if (correlationId == null || correlationId.isBlank()) {
        	        correlationId = UUID.randomUUID().toString();
        	    }

        	    GatewayErrorResponse errorResponse = new GatewayErrorResponse(
        	            Instant.now(),
        	            status.value(),
        	            "Too Many Requests",
        	            "Request limit exceeded. Please try again later.",
        	            exchange.getRequest().getURI().getPath(),
        	            correlationId
        	    );

        	    try {
        	        byte[] responseBytes =
        	                objectMapper.writeValueAsBytes(errorResponse);

        	        getHeaders().setContentType(MediaType.APPLICATION_JSON);
        	        getHeaders().remove("Content-Length");
        	        getHeaders().set(
        	                GatewayConstants.CORRELATION_ID_HEADER,
        	                correlationId
        	        );

        	        DataBuffer buffer = bufferFactory().wrap(responseBytes);

        	        return super.writeWith(Mono.just(buffer));

        	    } catch (Exception exception) {
        	        return Mono.error(exception);
        	    }
        	}

            @Override
            public Mono<Void> writeWith(org.reactivestreams.Publisher<? extends DataBuffer> body) {

                HttpStatusCode status = getStatusCode();

                if (status == null ||
                        (!status.is5xxServerError() &&
                         status.value() != HttpStatus.TOO_MANY_REQUESTS.value())) {

                    return super.writeWith(body);
                }

                return DataBufferUtils.join(Flux.from(body))
                        .flatMap(originalBuffer -> {

                            DataBufferUtils.release(originalBuffer);

                            String correlationId = exchange.getRequest()
                                    .getHeaders()
                                    .getFirst(GatewayConstants.CORRELATION_ID_HEADER);

                            if (correlationId == null || correlationId.isBlank()) {
                                correlationId = UUID.randomUUID().toString();
                            }
                            String error = status.value() == HttpStatus.TOO_MANY_REQUESTS.value()
                                    ? "Too Many Requests"
                                    : status.toString();

                            String message = status.value() == HttpStatus.TOO_MANY_REQUESTS.value()
                                    ? "Request limit exceeded. Please try again later."
                                    : "Downstream service returned an error";

                            GatewayErrorResponse errorResponse = new GatewayErrorResponse(
                                    Instant.now(),
                                    status.value(),
                                    error,
                                    message,
                                    exchange.getRequest().getURI().getPath(),
                                    correlationId
                            );

                            try {
                                byte[] responseBytes =
                                        objectMapper.writeValueAsBytes(errorResponse);

                                getHeaders().setContentType(MediaType.APPLICATION_JSON);
                                getHeaders().remove("Content-Length");
                                getHeaders().remove("Transfer-Encoding");
                                getHeaders().set(
                                        GatewayConstants.CORRELATION_ID_HEADER,
                                        correlationId
                                );

                                DataBuffer newBuffer =
                                        bufferFactory().wrap(responseBytes);

                                return super.writeWith(Mono.just(newBuffer));

                            } catch (Exception exception) {
                                return Mono.error(exception);
                            }
                        });
            }
        };

        return chain.filter(
                exchange.mutate()
                        .response(decoratedResponse)
                        .build()
        );
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 1;
    }
}
