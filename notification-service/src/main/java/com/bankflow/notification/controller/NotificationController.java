package com.bankflow.notification.controller;

import com.bankflow.notification.dto.NotificationResponse;
import com.bankflow.notification.security.CustomerAuthorizationService;
import com.bankflow.notification.service.NotificationService;
import com.bankflow.notification.utils.NotificationConstants;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(NotificationConstants.NOTIFICATION_API_PATH)
public class NotificationController {

    private final NotificationService notificationService;    
    private final CustomerAuthorizationService customerAuthorizationService;

    public NotificationController(
            NotificationService notificationService,
            CustomerAuthorizationService customerAuthorizationService) {

        this.notificationService = notificationService;
        this.customerAuthorizationService = customerAuthorizationService;
    }

    @GetMapping
    public ResponseEntity<Page<NotificationResponse>>
    getCustomerNotifications(
            @RequestParam(
                    NotificationConstants.CUSTOMER_ID_PARAM)
            UUID customerId,

            @RequestParam(
                    value = NotificationConstants.PAGE_PARAM,
                    defaultValue = "0")
            int page,

            @RequestParam(
                    value = NotificationConstants.SIZE_PARAM,
                    defaultValue = "10")
            int size) {
    	
    	customerAuthorizationService.validateCustomerOwnership(customerId);
        return ResponseEntity.ok(
                notificationService.getCustomerNotifications(
                        customerId,
                        page,
                        size));
    }

    @GetMapping(NotificationConstants.UNREAD_PATH)
    public ResponseEntity<Page<NotificationResponse>>
    getUnreadNotifications(
            @RequestParam(
                    NotificationConstants.CUSTOMER_ID_PARAM)
            UUID customerId,

            @RequestParam(
                    value = NotificationConstants.PAGE_PARAM,
                    defaultValue = "0")
            int page,

            @RequestParam(
                    value = NotificationConstants.SIZE_PARAM,
                    defaultValue = "10")
            int size) {
    	
    	customerAuthorizationService.validateCustomerOwnership(customerId);
        return ResponseEntity.ok(
                notificationService.getUnreadNotifications(
                        customerId,
                        page,
                        size));
    }

    @PatchMapping(NotificationConstants.MARK_READ_PATH)
    public ResponseEntity<NotificationResponse>
    markAsRead(
            @RequestParam(
                    NotificationConstants.CUSTOMER_ID_PARAM)
            UUID customerId,

            @PathVariable UUID notificationId) {
    	
    	customerAuthorizationService.validateCustomerOwnership(customerId);
        return ResponseEntity.ok(
                notificationService.markAsRead(
                        customerId,
                        notificationId));
    }
}