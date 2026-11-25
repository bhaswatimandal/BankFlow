package com.bankflow.transaction.config;

import com.bankflow.transaction.client.AccountClient;
import com.bankflow.transaction.client.FraudClient;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.time.Duration;

@Configuration
public class RestClientConfig {

    @Value("${account.service.base-url}")
    private String accountServiceBaseUrl;

    @Value("${account.service.connect-timeout}")
    private Duration connectTimeout;

    @Value("${account.service.read-timeout}")
    private Duration readTimeout;

    @Bean
    public RestClient accountRestClient(
            RestClient.Builder restClientBuilder) {

        HttpClientSettings settings =
                HttpClientSettings.defaults()
                        .withConnectTimeout(connectTimeout)
                        .withReadTimeout(readTimeout);

        return restClientBuilder
                .baseUrl(accountServiceBaseUrl)
                .requestFactory(
                        ClientHttpRequestFactoryBuilder
                                .detect()
                                .build(settings))
                .requestInterceptor((request, body, execution) -> {

                    Authentication authentication =
                            SecurityContextHolder.getContext()
                                    .getAuthentication();

                    if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
                        request.getHeaders().setBearerAuth(
                                jwtAuthentication.getToken().getTokenValue());
                    }

                    return execution.execute(request, body);
                })
                .build();
    }

    @Bean
    public AccountClient accountClient(
            RestClient accountRestClient) {

        RestClientAdapter adapter =
                RestClientAdapter.create(accountRestClient);

        HttpServiceProxyFactory factory =
                HttpServiceProxyFactory
                        .builderFor(adapter)
                        .build();

        return factory.createClient(AccountClient.class);
    }
    
    @Bean
    public FraudClient fraudClient(
            RestClient.Builder restClientBuilder,
            @Value("${fraud.service.base-url}") String fraudServiceBaseUrl) {

        RestClient restClient = restClientBuilder
                .baseUrl(fraudServiceBaseUrl)
                .requestInterceptor((request, body, execution) -> {

                    Authentication authentication =
                            SecurityContextHolder.getContext()
                                    .getAuthentication();

                    if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
                        request.getHeaders().setBearerAuth(
                                jwtAuthentication.getToken().getTokenValue());
                    }

                    return execution.execute(request, body);
                })
                .build();

        HttpServiceProxyFactory factory =
                HttpServiceProxyFactory
                        .builderFor(RestClientAdapter.create(restClient))
                        .build();

        return factory.createClient(FraudClient.class);
    }
}