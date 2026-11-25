package com.bankflow.gateway.security;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Map;

import org.springframework.security.oauth2.jwt.Jwt;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.cors.reactive.CorsConfigurationSource;



class SecurityConfigTest {

    @Test
    void shouldBeRegisteredAsConfiguration() {
        assertNotNull(SecurityConfig.class.getAnnotation(Configuration.class));
    }

    @Test
    void shouldExposeReactiveSecurityFilterChainBeanMethod() throws Exception {
        Method method = SecurityConfig.class.getDeclaredMethod(
                "securityWebFilterChain",
                org.springframework.security.config.web.server.ServerHttpSecurity.class,
                Converter.class,
                CorsConfigurationSource.class,
                GatewaySecurityErrorHandler.class);

        assertNotNull(method.getAnnotation(Bean.class));
        assertEquals(SecurityWebFilterChain.class, method.getReturnType());
    }
    @Test
    void shouldConvertRoleClaimToSpringSecurityAuthority() {
        var converter = new JwtAuthenticationConverterConfig()
                .jwtAuthenticationConverter();

        Jwt jwt = new Jwt("token", Instant.now(), Instant.now().plusSeconds(300),
                Map.of("alg", "HS256"), Map.of("sub", "user-123", "role", "CUSTOMER"));

        var authentication = converter.convert(jwt).block();

        assertNotNull(authentication);
        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_CUSTOMER")));
    }

    @Test
    void shouldConvertOperatorRole() {
        var converter = new JwtAuthenticationConverterConfig()
                .jwtAuthenticationConverter();

        Jwt jwt = new Jwt("token", Instant.now(), Instant.now().plusSeconds(300),
                Map.of("alg", "HS256"), Map.of("sub", "operator-1", "role", "OPERATOR"));

        var authentication = converter.convert(jwt).block();

        assertNotNull(authentication);
        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_OPERATOR")));
    }

}
