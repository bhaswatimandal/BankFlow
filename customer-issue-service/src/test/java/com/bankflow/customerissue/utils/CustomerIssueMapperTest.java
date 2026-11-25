package com.bankflow.customerissue.utils;

import com.bankflow.customerissue.dto.CustomerIssueRequest;
import com.bankflow.customerissue.dto.CustomerIssueResponse;
import com.bankflow.customerissue.entity.CustomerIssue;
import com.bankflow.customerissue.enums.IssueCategory;
import com.bankflow.customerissue.enums.IssuePriority;
import com.bankflow.customerissue.enums.IssueStatus;
import com.bankflow.customerissue.enums.ResolutionType;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CustomerIssueMapperTest {

    @Test
    void toEntity_shouldMapRequestFieldsAndSetDefaults() {

        UUID customerId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();

        CustomerIssueRequest request = new CustomerIssueRequest();
        request.setCustomerId(customerId);
        request.setTransactionId(transactionId);
        request.setCategory(IssueCategory.TRANSACTION_FAILED);
        request.setDescription("Transaction failed but amount was debited");

        CustomerIssue entity = CustomerIssueMapper.toEntity(request);

        assertNotNull(entity);
        assertEquals(transactionId, entity.getTransactionId());
        assertEquals(IssueCategory.TRANSACTION_FAILED, entity.getCategory());
        assertEquals("Transaction failed but amount was debited",
                entity.getDescription());

        assertEquals(IssuePriority.MEDIUM, entity.getPriority());
        assertEquals(IssueStatus.OPEN, entity.getStatus());
    }

    @Test
    void toEntity_shouldThrowExceptionWhenRequestIsNull() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> CustomerIssueMapper.toEntity(null)
        );

        assertEquals("Issue request is required", exception.getMessage());
    }

    @Test
    void toResponse_shouldMapAllEntityFields() {

        UUID issueId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();

        LocalDateTime createdAt = LocalDateTime.now().minusHours(2);
        LocalDateTime updatedAt = LocalDateTime.now();

        CustomerIssue entity = new CustomerIssue();
        entity.setIssueId(issueId);
        entity.setCustomerId(customerId);
        entity.setTransactionId(transactionId);
        entity.setCategory(IssueCategory.TRANSACTION_FAILED);
        entity.setDescription("Transaction failed");
        entity.setPriority(IssuePriority.HIGH);
        entity.setStatus(IssueStatus.RESOLVED);
        entity.setResolutionType(ResolutionType.AI_RESOLVED);
        entity.setAiConfidence(new BigDecimal("0.9500"));
        entity.setAssignedOperator("operator-101");
        entity.setResolutionNotes("Issue resolved successfully");

        // Set timestamps through reflection because the entity has no setters.
        setField(entity, "createdAt", createdAt);
        setField(entity, "updatedAt", updatedAt);

        CustomerIssueResponse response = CustomerIssueMapper.toResponse(entity);

        assertNotNull(response);
        assertEquals(issueId, response.getIssueId());
        assertEquals(customerId, response.getCustomerId());
        assertEquals(transactionId, response.getTransactionId());
        assertEquals(IssueCategory.TRANSACTION_FAILED, response.getCategory());
        assertEquals("Transaction failed", response.getDescription());
        assertEquals(IssuePriority.HIGH, response.getPriority());
        assertEquals(IssueStatus.RESOLVED, response.getStatus());
        assertEquals(ResolutionType.AI_RESOLVED, response.getResolutionType());
        assertEquals(new BigDecimal("0.9500"), response.getAiConfidence());
        assertEquals("operator-101", response.getAssignedOperator());
        assertEquals("Issue resolved successfully", response.getResolutionNotes());
        assertEquals(createdAt, response.getCreatedAt());
        assertEquals(updatedAt, response.getUpdatedAt());
    }

    @Test
    void toResponse_shouldThrowExceptionWhenEntityIsNull() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> CustomerIssueMapper.toResponse(null)
        );

        assertEquals("Customer issue is required", exception.getMessage());
    }

    private void setField(
            CustomerIssue entity,
            String fieldName,
            Object value) {

        try {
            var field = CustomerIssue.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(entity, value);
        } catch (ReflectiveOperationException exception) {
            fail("Unable to set field: " + fieldName, exception);
        }
    }
}