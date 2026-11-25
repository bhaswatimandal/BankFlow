
package com.bankflow.gateway.security;

import com.bankflow.gateway.constants.GatewayConstants;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import reactor.core.publisher.Mono;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http,
            Converter<Jwt, Mono<AbstractAuthenticationToken>> jwtAuthenticationConverter,
            CorsConfigurationSource corsConfigurationSource,GatewaySecurityErrorHandler gatewaySecurityErrorHandler) {

        return http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .exceptionHandling(exceptionHandling -> exceptionHandling
                        .authenticationEntryPoint(gatewaySecurityErrorHandler)
                        .accessDeniedHandler(gatewaySecurityErrorHandler)
                )
                .authorizeExchange(exchange -> exchange

                        // Public endpoints
                		// Public authentication endpoints
                		.pathMatchers(
                		        HttpMethod.POST,
                		        GatewayConstants.AUTH_REGISTER_PATH,
                		        GatewayConstants.AUTH_LOGIN_PATH,
                		        GatewayConstants.AUTH_REFRESH_PATH,
                		        GatewayConstants.AUTH_LOGOUT_PATH
                		).permitAll()

                        .pathMatchers(
                                GatewayConstants.HEALTH_PATH
                        ).permitAll()

                        // Internal Account endpoints must not be exposed
                        // through the public API Gateway
                        .pathMatchers(
                                GatewayConstants.INTERNAL_ACCOUNT_PATH
                        ).denyAll()

                        // Account: read access
                        .pathMatchers(
                                HttpMethod.GET,
                                GatewayConstants.ACCOUNT_API_PATH
                        ).hasAnyRole(
                                GatewayConstants.ROLE_CUSTOMER,
                                GatewayConstants.ROLE_OPERATOR,
                                GatewayConstants.ROLE_ADMIN
                        )

                        // Account: write access
                        .pathMatchers(
                                GatewayConstants.ACCOUNT_API_PATH
                        ).hasAnyRole(
                                GatewayConstants.ROLE_CUSTOMER,
                                GatewayConstants.ROLE_ADMIN
                        )

                        // Transaction: read access
                        .pathMatchers(
                                HttpMethod.GET,
                                GatewayConstants.TRANSACTION_API_PATH
                        ).hasAnyRole(
                                GatewayConstants.ROLE_CUSTOMER,
                                GatewayConstants.ROLE_OPERATOR,
                                GatewayConstants.ROLE_ADMIN
                        )

                        // Transaction: write access
                        .pathMatchers(
                                GatewayConstants.TRANSACTION_API_PATH
                        ).hasAnyRole(
                                GatewayConstants.ROLE_CUSTOMER,
                                GatewayConstants.ROLE_ADMIN
                        )

                        // Fraud: operator and admin only
                        
                        .pathMatchers(
                                HttpMethod.GET,
                                "/api/v1/fraud/alerts"
                        ).hasAnyRole(
                                GatewayConstants.ROLE_CUSTOMER,
                                GatewayConstants.ROLE_OPERATOR,
                                GatewayConstants.ROLE_ADMIN
                        )
                        
                        .pathMatchers(
                                GatewayConstants.FRAUD_API_PATH
                        ).hasAnyRole(
                                GatewayConstants.ROLE_OPERATOR,
                                GatewayConstants.ROLE_ADMIN
                        )
                        

                        // Customer Issue: create
                        .pathMatchers(
                                HttpMethod.POST,
                                GatewayConstants.CUSTOMER_ISSUE_BASE_PATH
                        ).hasRole(GatewayConstants.ROLE_CUSTOMER)

                        // Customer Issue: get by issue ID
                        .pathMatchers(
                                HttpMethod.GET,
                                GatewayConstants.CUSTOMER_ISSUE_BY_ID_PATH
                        ).hasRole(GatewayConstants.ROLE_CUSTOMER)

                        // Customer Issue: list
                        .pathMatchers(
                                HttpMethod.GET,
                                GatewayConstants.CUSTOMER_ISSUE_BASE_PATH
                        ).hasAnyRole(
                                GatewayConstants.ROLE_CUSTOMER,
                                GatewayConstants.ROLE_OPERATOR,
                                GatewayConstants.ROLE_ADMIN
                        )

                        // Customer Issue: update status
                        .pathMatchers(
                                HttpMethod.PATCH,
                                GatewayConstants.CUSTOMER_ISSUE_STATUS_PATH
                        ).hasAnyRole(
                                GatewayConstants.ROLE_ADMIN,
                                GatewayConstants.ROLE_AI_SERVICE,
                                GatewayConstants.ROLE_OPERATOR
                        )

                        // Customer Issue: assign
                        .pathMatchers(
                                HttpMethod.PATCH,
                                GatewayConstants.CUSTOMER_ISSUE_ASSIGN_PATH
                        ).hasAnyRole(
                                GatewayConstants.ROLE_ADMIN,
                                GatewayConstants.ROLE_OPERATOR
                        )

                        // Customer Issue: resolve
                        .pathMatchers(
                                HttpMethod.PATCH,
                                GatewayConstants.CUSTOMER_ISSUE_RESOLVE_PATH
                        ).hasAnyRole(
                                GatewayConstants.ROLE_OPERATOR,
                                GatewayConstants.ROLE_ADMIN,
                                GatewayConstants.ROLE_AI_SERVICE
                        )

                        // Customer Assistant: customer-facing access
                        .pathMatchers(
                                GatewayConstants.CUSTOMER_ASSISTANT_API_PATH
                        ).hasAnyRole(
                                GatewayConstants.ROLE_CUSTOMER,
                                GatewayConstants.ROLE_ADMIN
                        )

                        // Notifications: authenticated customer/support/admin access
                        .pathMatchers(
                                GatewayConstants.NOTIFICATION_API_PATH
                        ).hasAnyRole(
                                GatewayConstants.ROLE_CUSTOMER,
                                GatewayConstants.ROLE_OPERATOR,
                                GatewayConstants.ROLE_ADMIN
                        )

                        // Other endpoints remain authenticated
                        .anyExchange().authenticated()
                )

                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(
                                        jwtAuthenticationConverter
                                )
                        )
                )

                .build();
    }
}
