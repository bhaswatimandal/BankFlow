package com.bankflow.customerissue.repository;

import com.bankflow.customerissue.entity.CustomerIssue;
import com.bankflow.customerissue.enums.IssueCategory;
import com.bankflow.customerissue.enums.IssuePriority;
import com.bankflow.customerissue.enums.IssueStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class CustomerIssueRepositoryTest {

    @Autowired
    private CustomerIssueRepository customerIssueRepository;

    private UUID customerId;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
    }

    private CustomerIssue createIssue(UUID customerId, String description) {
        CustomerIssue issue = new CustomerIssue();
        issue.setCustomerId(customerId);
        issue.setCategory(IssueCategory.OTHER);
        issue.setDescription(description);
        issue.setPriority(IssuePriority.MEDIUM);
        issue.setStatus(IssueStatus.OPEN);
        return issue;
    }

    @Test
    void saveShouldGenerateIdAndTimestamps() {
        CustomerIssue issue = createIssue(customerId, "Transaction pending");

        CustomerIssue savedIssue = customerIssueRepository.saveAndFlush(issue);

        assertNotNull(savedIssue.getIssueId());
        assertNotNull(savedIssue.getCreatedAt());
        assertNotNull(savedIssue.getUpdatedAt());
    }

    @Test
    void findByIdShouldReturnSavedIssue() {
        CustomerIssue savedIssue = customerIssueRepository.saveAndFlush(
                createIssue(customerId, "Unable to transfer money"));

        var result = customerIssueRepository.findById(savedIssue.getIssueId());

        assertTrue(result.isPresent());
        assertEquals(customerId, result.orElseThrow().getCustomerId());
        assertEquals("Unable to transfer money",
                result.orElseThrow().getDescription());
    }

    @Test
    void findByCustomerIdShouldReturnOnlyMatchingIssues() {
        UUID anotherCustomerId = UUID.randomUUID();

        customerIssueRepository.save(
                createIssue(customerId, "First customer issue"));
        customerIssueRepository.save(
                createIssue(customerId, "Second customer issue"));
        customerIssueRepository.save(
                createIssue(anotherCustomerId, "Another customer issue"));

        var results = customerIssueRepository.findByCustomerId(
                customerId,
                org.springframework.data.domain.PageRequest.of(0, 10));

        assertEquals(2, results.getTotalElements());
        assertTrue(results.getContent().stream()
                .allMatch(issue -> customerId.equals(issue.getCustomerId())));
    }

    @Test
    void deleteShouldRemoveIssue() {
        CustomerIssue savedIssue = customerIssueRepository.saveAndFlush(
                createIssue(customerId, "Issue to delete"));

        customerIssueRepository.deleteById(savedIssue.getIssueId());
        customerIssueRepository.flush();

        assertFalse(customerIssueRepository
                .findById(savedIssue.getIssueId()).isPresent());
    }
}