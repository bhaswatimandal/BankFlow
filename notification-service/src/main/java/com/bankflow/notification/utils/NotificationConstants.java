package com.bankflow.notification.utils;

public final class NotificationConstants {

    private NotificationConstants() {
        // Utility class
    }

    public static final String STATUS_UNREAD =
            "UNREAD";

    public static final String STATUS_READ =
            "READ";

    public static final String INVALID_EVENT_MESSAGE =
            "Notification event must not be null";

    public static final String EVENT_ID_REQUIRED_MESSAGE =
            "Notification event ID must not be null";

    public static final String NOTIFICATION_ID_REQUIRED_MESSAGE =
            "Notification ID must not be null";

    public static final String CUSTOMER_ID_REQUIRED_MESSAGE =
            "Customer ID must not be null";

    public static final String NOTIFICATION_NOT_FOUND_MESSAGE =
            "Notification not found";

    public static final String INVALID_PAGE_MESSAGE =
            "Page must not be negative";

    public static final String INVALID_PAGE_SIZE_MESSAGE =
            "Page size must be greater than zero";

    public static final String CREATED_AT_SORT_FIELD =
            "createdAt";
    public static final String NOTIFICATION_API_PATH =
            "/api/v1/notifications";

    public static final String UNREAD_PATH =
            "/unread";

    public static final String MARK_READ_PATH =
            "/{notificationId}/read";

    public static final String CUSTOMER_ID_PARAM =
            "customerId";

    public static final String PAGE_PARAM =
            "page";

    public static final String SIZE_PARAM =
            "size";

    public static final int DEFAULT_PAGE =
            0;

    public static final int DEFAULT_PAGE_SIZE =
            10;

    public static final String JWT_ISSUER = "bankflow-auth";}