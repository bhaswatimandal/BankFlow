package com.bankflow.fraud.rule;

import com.bankflow.fraud.config.FraudRulesProperties;
import com.bankflow.fraud.dto.FraudEvaluationRequest;
import com.bankflow.fraud.enums.FraudDecision;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class FraudRuleEngine {

    private final List<FraudRule> fraudRules;
    private final FraudRulesProperties fraudRulesProperties;

    public FraudRuleEngine(
            List<FraudRule> fraudRules,
            FraudRulesProperties fraudRulesProperties) {

        this.fraudRules = fraudRules;
        this.fraudRulesProperties = fraudRulesProperties;
    }

    public FraudRuleEngineResult evaluate(
            FraudEvaluationRequest request) {

        int totalRiskScore = 0;

        List<String> triggeredRules =
                new ArrayList<>();

        for (FraudRule fraudRule : fraudRules) {

            FraudRuleResult result =
                    fraudRule.evaluate(request);

            if (result == null) {
                continue;
            }

            if (result.isTriggered()) {

                totalRiskScore += result.getRiskScore();

                triggeredRules.add(
                        result.getRuleCode());
            }
        }

        FraudDecision decision =
                determineDecision(totalRiskScore);

        return new FraudRuleEngineResult(
                decision,
                totalRiskScore,
                triggeredRules);
    }

    private FraudDecision determineDecision(
            int riskScore) {

        if (riskScore >=
                fraudRulesProperties
                        .getRisk()
                        .getBlockThreshold()) {

            return FraudDecision.BLOCK;
        }

        if (riskScore >=
                fraudRulesProperties
                        .getRisk()
                        .getReviewThreshold()) {

            return FraudDecision.REVIEW;
        }

        return FraudDecision.APPROVE;
    }
}