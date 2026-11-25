package com.bankflow.customerissue.config;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {
	
	@Bean
	public RestClient transactionRestClient(
	        @Value("${transaction.service.base-url}") String baseUrl) {

	    SimpleClientHttpRequestFactory requestFactory =
	            new SimpleClientHttpRequestFactory();

	    requestFactory.setConnectTimeout(Duration.ofSeconds(2));
	    requestFactory.setReadTimeout(Duration.ofSeconds(3));

	    return RestClient.builder()
	            .baseUrl(baseUrl)
	            .requestFactory(requestFactory)
	            .requestInterceptor((request, body, execution) -> {

	                Authentication authentication =
	                        SecurityContextHolder.getContext()
	                                .getAuthentication();

	                if (authentication instanceof JwtAuthenticationToken jwtAuthentication
	                        && authentication.isAuthenticated()) {

	                    request.getHeaders().setBearerAuth(
	                            jwtAuthentication.getToken().getTokenValue());
	                }

	                return execution.execute(request, body);
	            })
	            .build();
	}
    
    @Bean
    public RestClient accountRestClient(
            @Value("${account.service.base-url}") String baseUrl) {

        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(Duration.ofSeconds(2));
        requestFactory.setReadTimeout(Duration.ofSeconds(3));

        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }
}