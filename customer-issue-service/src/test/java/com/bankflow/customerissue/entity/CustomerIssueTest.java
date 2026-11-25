package com.bankflow.customerissue.entity;

import com.bankflow.customerissue.enums.IssueCategory;
import com.bankflow.customerissue.enums.IssuePriority;
import com.bankflow.customerissue.enums.IssueStatus;
import com.bankflow.customerissue.enums.ResolutionType;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CustomerIssueTest {

    @Test
    void onCreateShouldInitializeDefaultValues() {
        CustomerIssue issue = new CustomerIssue();

        LocalDateTime before = LocalDateTime.now();
        issue.onCreate();
        LocalDateTime after = LocalDateTime.now();

        assertNotNull(issue.getIssueId());
        assertEquals(IssueStatus.OPEN, issue.getStatus());
        assertEquals(IssuePriority.MEDIUM, issue.getPriority());

        assertNotNull(issue.getCreatedAt());
        assertNotNull(issue.getUpdatedAt());

        assertFalse(issue.getCreatedAt().isBefore(before));
        assertFalse(issue.getCreatedAt().isAfter(after));

        assertFalse(issue.getUpdatedAt().isBefore(before));
        assertFalse(issue.getUpdatedAt().isAfter(after));
    }

    @Test
    void onCreateShouldPreserveExistingIdStatusPriorityAndCreatedAt() {
        CustomerIssue issue = new CustomerIssue();

        UUID existingId = UUID.randomUUID();
        LocalDateTime existingCreatedAt =
                LocalDateTime.of(2025, 1, 1, 10, 0);

        issue.setIssueId(existingId);
        issue.setStatus(IssueStatus.AI_ANALYZING);
        issue.setPriority(IssuePriority.HIGH);

        // createdAt has no public setter, so initialize it through reflection.
        setCreatedAt(issue, existingCreatedAt);

        issue.onCreate();

        assertEquals(existingId, issue.getIssueId());
        assertEquals(IssueStatus.AI_ANALYZING, issue.getStatus());
        assertEquals(IssuePriority.HIGH, issue.getPriority());
        assertEquals(existingCreatedAt, issue.getCreatedAt());
        assertNotNull(issue.getUpdatedAt());
    }

    @Test
    void onUpdateShouldRefreshUpdatedAt() throws InterruptedException {
        CustomerIssue issue = new CustomerIssue();

        issue.onCreate();

        LocalDateTime previousUpdatedAt = issue.getUpdatedAt();

        Thread.sleep(2);

        issue.onUpdate();

        assertNotNull(issue.getUpdatedAt());
        assertTrue(issue.getUpdatedAt().isAfter(previousUpdatedAt));
    }

    @Test
    void gettersAndSettersShouldPreserveFieldValues() {
        CustomerIssue issue = new CustomerIssue();

        UUID issueId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();

        issue.setIssueId(issueId);
        issue.setCustomerId(customerId);
        issue.setTransactionId(transactionId);
        issue.setCategory(IssueCategory.OTHER);
        issue.setDescription("Transaction is pending");
        issue.setPriority(IssuePriority.HIGH);
        issue.setStatus(IssueStatus.ESCALATED);
        issue.setResolutionType(ResolutionType.HUMAN_RESOLVED);
        issue.setAiConfidence(new BigDecimal("0.9500"));
        issue.setAssignedOperator("operator-101");
        issue.setResolutionNotes("Resolved after investigation");

        assertEquals(issueId, issue.getIssueId());
        assertEquals(customerId, issue.getCustomerId());
        assertEquals(transactionId, issue.getTransactionId());
        assertEquals(IssueCategory.OTHER, issue.getCategory());
        assertEquals("Transaction is pending", issue.getDescription());
        assertEquals(IssuePriority.HIGH, issue.getPriority());
        assertEquals(IssueStatus.ESCALATED, issue.getStatus());
        assertEquals(ResolutionType.HUMAN_RESOLVED, issue.getResolutionType());
        assertEquals(new BigDecimal("0.9500"), issue.getAiConfidence());
        assertEquals("operator-101", issue.getAssignedOperator());
        assertEquals("Resolved after investigation", issue.getResolutionNotes());
    }

    @Test
    void onCreateShouldGenerateIdWhenIdIsMissing() {
        CustomerIssue issue = new CustomerIssue();

        issue.onCreate();

        assertNotNull(issue.getIssueId());
    }

    private void setCreatedAt(
            CustomerIssue issue,
            LocalDateTime createdAt) {

        try {
            var field = CustomerIssue.class.getDeclaredField("createdAt");
            field.setAccessible(true);
            field.set(issue, createdAt);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(
                    "Could not initialize createdAt for the test",
                    exception);
        }
    }
}