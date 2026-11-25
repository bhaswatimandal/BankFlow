package com.bankflow.audit.controller;

import com.bankflow.audit.utils.AuditConstants;
import com.bankflow.audit.dto.AuditLogResponse;
import com.bankflow.audit.service.AuditLogService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(AuditConstants.AUDIT_LOG_API_PATH)
public class AuditLogController {

    private static final Logger log =
            LoggerFactory.getLogger(AuditLogController.class);

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public ResponseEntity<Page<AuditLogResponse>> getAuditLogs(
            @RequestParam(required = false) String serviceName,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String actorType,
            @RequestParam(required = false) String outcome,
            @PageableDefault(
                    size = 20,
                    sort = "eventTimestamp",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        try {
            Page<AuditLogResponse> auditLogs =
                    auditLogService.getAuditLogs(
                            serviceName,
                            eventType,
                            actorType,
                            outcome,
                            pageable
                    );

            return ResponseEntity.ok(auditLogs);

        } catch (Exception exception) {
            log.error("Error while fetching audit logs", exception);
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .build();
        }
    }
}