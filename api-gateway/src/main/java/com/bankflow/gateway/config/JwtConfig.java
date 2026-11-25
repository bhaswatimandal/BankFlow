
package com.bankflow.gateway.config;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;

import com.bankflow.gateway.constants.GatewayConstants;

@Configuration
public class JwtConfig {

    private final SecretKey secretKey;

    private final String jwtIssuer;

    public JwtConfig(
            @Value(GatewayConstants.JWT_SECRET_PROPERTY)
            String encodedSecret,

            @Value(GatewayConstants.JWT_ISSUER_PROPERTY)
            String jwtIssuer) {

        byte[] decodedSecret;

        try {
            decodedSecret = Base64.getDecoder().decode(encodedSecret);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "JWT secret must contain a valid Base64-encoded secret",
                    exception);
        }

        if (decodedSecret.length
                < GatewayConstants.JWT_MINIMUM_SECRET_LENGTH) {

            throw new IllegalStateException(
                    "JWT secret must contain at least 32 decoded bytes");
        }

        this.secretKey = new SecretKeySpec(
                decodedSecret,
                GatewayConstants.JWT_ALGORITHM);

        this.jwtIssuer = jwtIssuer;
    }

    @Bean
    public ReactiveJwtDecoder reactiveJwtDecoder() {

        NimbusReactiveJwtDecoder decoder =
                NimbusReactiveJwtDecoder
                        .withSecretKey(secretKey)
                        .macAlgorithm(MacAlgorithm.HS256)
                        .build();

        OAuth2TokenValidator<Jwt> validator =
                JwtValidators.createDefaultWithIssuer(jwtIssuer);

        decoder.setJwtValidator(validator);

        return decoder;
    }
}
