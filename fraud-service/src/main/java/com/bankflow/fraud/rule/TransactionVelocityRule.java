package com.bankflow.fraud.rule;

import com.bankflow.fraud.config.FraudRulesProperties;
import com.bankflow.fraud.dto.FraudEvaluationRequest;
import com.bankflow.fraud.store.TransactionVelocityStore;
import com.bankflow.fraud.utils.FraudConstants;
import org.springframework.stereotype.Component;

@Component
public class TransactionVelocityRule implements FraudRule {

    private final TransactionVelocityStore transactionVelocityStore;
    private final FraudRulesProperties fraudRulesProperties;

    public TransactionVelocityRule(
            TransactionVelocityStore transactionVelocityStore,
            FraudRulesProperties fraudRulesProperties) {

        this.transactionVelocityStore =
                transactionVelocityStore;

        this.fraudRulesProperties =
                fraudRulesProperties;
    }

    @Override
    public FraudRuleResult evaluate(
            FraudEvaluationRequest request) {

        if (request == null ||
                request.getSourceAccountId() == null) {

            return new FraudRuleResult(
                    false,
                    0,
                    FraudConstants.RULE_HIGH_TRANSACTION_VELOCITY);
        }

        long transactionCount =
                transactionVelocityStore
                        .incrementTransactionCount(
                                request.getSourceAccountId());

        int maxTransactions =
                fraudRulesProperties
                        .getVelocity()
                        .getMaxTransactions();

        boolean triggered =
                transactionCount > maxTransactions;

        if (!triggered) {

            return new FraudRuleResult(
                    false,
                    0,
                    FraudConstants.RULE_HIGH_TRANSACTION_VELOCITY);
        }

        return new FraudRuleResult(
                true,
                fraudRulesProperties
                        .getVelocity()
                        .getRiskScore(),
                FraudConstants.RULE_HIGH_TRANSACTION_VELOCITY);
    }
}