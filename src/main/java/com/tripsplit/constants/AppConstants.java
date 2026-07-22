package com.tripsplit.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AppConstants {

    // API Paths
    public static final String API_BASE_PATH = "/api/v1";
    public static final String AUTH_PATH = "/auth";
    public static final String USERS_PATH = "/users";
    public static final String GROUPS_PATH = "/groups";
    public static final String EXPENSES_PATH = "/expenses";
    public static final String SETTLEMENTS_PATH = "/settlements";
    public static final String NOTIFICATIONS_PATH = "/notifications";
    public static final String ACTIVITIES_PATH = "/activities";
    public static final String RECEIPTS_PATH = "/receipts";

    // Security
    public static final String TOKEN_PREFIX = "Bearer ";
    public static final String AUTHORIZATION_HEADER = "Authorization";
    public static final String CLAIM_ROLES = "roles";
    public static final String CLAIM_USER_ID = "userId";
    public static final String CLAIM_EMAIL = "email";

    // Pagination
    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    // Validation
    public static final int MIN_PASSWORD_LENGTH = 8;
    public static final int MAX_PASSWORD_LENGTH = 128;
    public static final int MIN_NAME_LENGTH = 2;
    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_EMAIL_LENGTH = 255;
    public static final int MAX_DESCRIPTION_LENGTH = 500;

    // Date/Time
    public static final String DATE_TIME_FORMAT = "yyyy-MM-dd'T'HH:mm:ss'Z'";
    public static final String DATE_FORMAT = "yyyy-MM-dd";
    public static final String TIMEZONE_UTC = "UTC";

    // Currency
    public static final String DEFAULT_CURRENCY = "USD";

    // File Upload
    public static final String DEFAULT_UPLOAD_DIR = "uploads";
    public static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10 MB
    public static final String[] ALLOWED_CONTENT_TYPES = {
            "image/jpeg", "image/png", "image/gif", "image/bmp",
            "image/webp", "application/pdf"
    };
}
