package com.bankflow.customerissue.ai;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EscalationDecisionServiceTest {

    private EscalationDecisionService escalationDecisionService;

    @BeforeEach
    void setUp() {
        escalationDecisionService = new EscalationDecisionService();
    }

    @Test
    void shouldRequireEscalationForFraudMessage() {
        EscalationDecision result =
                escalationDecisionService.evaluate("I suspect fraud in my account");

        assertEquals(EscalationDecision.REQUIRED, result);
    }

    @Test
    void shouldRequireEscalationForUnauthorizedTransaction() {
        EscalationDecision result =
                escalationDecisionService.evaluate("I noticed an unauthorized transaction");

        assertEquals(EscalationDecision.REQUIRED, result);
    }

    @Test
    void shouldRequireEscalationWhenCustomerRequestsHumanAgent() {
        EscalationDecision result =
                escalationDecisionService.evaluate("I want to speak to a human agent");

        assertEquals(EscalationDecision.REQUIRED, result);
    }

    @Test
    void shouldRequireEscalationForFailedTransactionWithMoneyDeducted() {
        EscalationDecision result =
                escalationDecisionService.evaluate("Money deducted but transaction failed");

        assertEquals(EscalationDecision.REQUIRED, result);
    }

    @Test
    void shouldNotRequireEscalationForGeneralQuestion() {
        EscalationDecision result =
                escalationDecisionService.evaluate("How do I check my transaction status?");

        assertEquals(EscalationDecision.NOT_REQUIRED, result);
    }

    @Test
    void shouldNotRequireEscalationForBlankMessage() {
        assertEquals(
                EscalationDecision.NOT_REQUIRED,
                escalationDecisionService.evaluate("   ")
        );
    }

    @Test
    void shouldNotRequireEscalationForNullMessage() {
        assertEquals(
                EscalationDecision.NOT_REQUIRED,
                escalationDecisionService.evaluate(null)
        );
    }

    @Test
    void shouldHandleUppercaseKeywords() {
        EscalationDecision result =
                escalationDecisionService.evaluate("I SUSPECT FRAUD");

        assertEquals(EscalationDecision.REQUIRED, result);
    }
    
    @Test
    void shouldRequireEscalationForAccountAccessWithoutPermission() {
        assertEquals(
                EscalationDecision.REQUIRED,
                escalationDecisionService.evaluate(
                        "Someone accessed my account without permission"
                )
        );
    }

    @Test
    void shouldRequireEscalationForStolenCard() {
        assertEquals(
                EscalationDecision.REQUIRED,
                escalationDecisionService.evaluate(
                        "My card has been stolen"
                )
        );
    }
    

    @Test
    void shouldRequireEscalationForTransactionDispute() {
        assertEquals(
                EscalationDecision.REQUIRED,
                escalationDecisionService.evaluate(
                        "I want to dispute a transaction"
                )
        );
    }

    @Test
    void shouldNotRequireEscalationForGeneralBankingQuestion() {
        assertEquals(
                EscalationDecision.NOT_REQUIRED,
                escalationDecisionService.evaluate(
                        "What is the difference between NEFT and RTGS?"
                )
        );
    }

    @Test
    void shouldHandleMixedCaseEscalationKeywords() {
        assertEquals(
                EscalationDecision.REQUIRED,
                escalationDecisionService.evaluate(
                        "I SUSPECT FRAUD in my account"
                )
        );
    }
    
    @Test
    void shouldNotRequireEscalationWhenKeywordAppearsInsideAnotherWord() {
        assertEquals(
                EscalationDecision.NOT_REQUIRED,
                escalationDecisionService.evaluate(
                        "I want to know about fraudster prevention terminology"
                )
        );
    }
}