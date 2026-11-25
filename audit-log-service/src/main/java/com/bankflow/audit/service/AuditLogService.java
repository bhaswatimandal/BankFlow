package com.bankflow.audit.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.bankflow.audit.dto.AuditEvent;
import com.bankflow.audit.dto.AuditLogResponse;
import com.bankflow.audit.dto.CustomerIssueEvent;

public interface AuditLogService {

    void saveAuditEvent(AuditEvent auditEvent);
    
    void saveCustomerIssueEvent(CustomerIssueEvent event);
    
    Page<AuditLogResponse> getAuditLogs(
            String serviceName,
            String eventType,
            String actorType,
            String outcome,
            Pageable pageable
    );
}