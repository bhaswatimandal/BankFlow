
package com.bankflow.gateway.config;

import java.security.Principal;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import reactor.core.publisher.Mono;

@Configuration
public class RateLimitConfig {

    @Bean
    public KeyResolver clientKeyResolver() {

        return exchange -> exchange.getPrincipal()
                .map(Principal::getName)
                .filter(username -> username != null && !username.isBlank())
                .switchIfEmpty(Mono.fromSupplier(() -> {
                    if (exchange.getRequest().getRemoteAddress() == null
                            || exchange.getRequest().getRemoteAddress().getAddress() == null) {
                        return "unknown-client";
                    }

                    return exchange.getRequest()
                            .getRemoteAddress()
                            .getAddress()
                            .getHostAddress();
                }));
    }
}
