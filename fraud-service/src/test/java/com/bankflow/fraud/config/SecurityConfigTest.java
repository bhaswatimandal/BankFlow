
package com.bankflow.fraud.config;

import com.bankflow.fraud.service.FraudEvaluationService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FraudEvaluationService fraudEvaluationService;

    @Test
    void shouldRequireAuthenticationForFraudEvaluation()
            throws Exception {

        mockMvc.perform(
                post("/api/v1/fraud/evaluate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
        ).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRequireAuthenticationForEvaluationLookup()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/fraud/transaction/" + UUID.randomUUID())
        ).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowPublicHealthEndpoint()
            throws Exception {

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }
}
