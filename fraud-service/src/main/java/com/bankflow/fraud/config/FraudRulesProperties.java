package com.bankflow.fraud.config;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "fraud.rules")
@Validated
public class FraudRulesProperties {

    private Velocity velocity = new Velocity();

    private HighAmount highAmount = new HighAmount();
    
    private Risk risk = new Risk();
    
    public Risk getRisk() {
        return risk;
    }

    public void setRisk(Risk risk) {
        this.risk = risk;
    }

    public Velocity getVelocity() {
        return velocity;
    }

    public void setVelocity(Velocity velocity) {
        this.velocity = velocity;
    }

    public HighAmount getHighAmount() {
        return highAmount;
    }

    public void setHighAmount(HighAmount highAmount) {
        this.highAmount = highAmount;
    }

    public static class Velocity {

        @Min(
                value = 1,
                message = "Maximum transactions must be at least 1")
        private int maxTransactions;

        @Min(
                value = 1,
                message = "Velocity window must be at least 1 second")
        private long windowSeconds;

        public int getMaxTransactions() {
            return maxTransactions;
        }

        public void setMaxTransactions(int maxTransactions) {
            this.maxTransactions = maxTransactions;
        }

        public long getWindowSeconds() {
            return windowSeconds;
        }

        public void setWindowSeconds(long windowSeconds) {
            this.windowSeconds = windowSeconds;
        }
        
        @Min(
                value = 1,
                message = "Velocity risk score must be greater than zero")
        private int riskScore;

        public int getRiskScore() {
            return riskScore;
        }

        public void setRiskScore(int riskScore) {
            this.riskScore = riskScore;
        }
    }

    public static class HighAmount {

        @DecimalMin(
                value = "0.01",
                message = "High amount threshold must be greater than zero")
        private BigDecimal threshold;

        public BigDecimal getThreshold() {
            return threshold;
        }

        public void setThreshold(BigDecimal threshold) {
            this.threshold = threshold;
        }
        @Min(
                value = 1,
                message = "High amount risk score must be greater than zero")
        private int riskScore;

        public int getRiskScore() {
            return riskScore;
        }

        public void setRiskScore(int riskScore) {
            this.riskScore = riskScore;
        }
    }
    
    public static class Risk {

        @Min(
                value = 0,
                message = "Review threshold must not be negative")
        private int reviewThreshold;

        @Min(
                value = 1,
                message = "Block threshold must be greater than zero")
        private int blockThreshold;

        public int getReviewThreshold() {
            return reviewThreshold;
        }

        public void setReviewThreshold(int reviewThreshold) {
            this.reviewThreshold = reviewThreshold;
        }

        public int getBlockThreshold() {
            return blockThreshold;
        }

        public void setBlockThreshold(int blockThreshold) {
            this.blockThreshold = blockThreshold;
        }
    }
}