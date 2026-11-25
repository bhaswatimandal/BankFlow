package com.bankflow.gateway.integration;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;

import com.bankflow.gateway.ApiGatewayApplication;

@SpringBootTest(
	    classes = ApiGatewayApplication.class,
	    webEnvironment = SpringBootTest.WebEnvironment.MOCK,
	    properties = {
	        "bankflow.jwt.secret=VGhpc0lzQVN1ZmZpY2llbnRseUxvbmdTZWNyZXRLZXlGb3JCYW5rRmxvdw==",
	        "bankflow.jwt.issuer=bankflow-auth"
	    }
	)
class GatewayRateLimitIntegrationTest {

	@Autowired
	@Qualifier("generalApiRateLimiter")
	private RedisRateLimiter generalApiRateLimiter;

	@Autowired
	@Qualifier("loginRateLimiter")
	private RedisRateLimiter loginRateLimiter;

    @Test
    void shouldLoadBothRateLimiterBeansFromApplicationContext() {
        assertNotNull(generalApiRateLimiter);
        assertNotNull(loginRateLimiter);
        assertNotSame(generalApiRateLimiter, loginRateLimiter);
    }
}
