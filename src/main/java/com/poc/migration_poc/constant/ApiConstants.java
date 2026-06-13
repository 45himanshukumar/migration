package com.poc.migration_poc.constant;

public final class ApiConstants {
    private ApiConstants() {}

    public static final String API_BASE      = "/api";
    public static final String AUTH_BASE     = API_BASE + "/auth";
    public static final String S3_BASE       = API_BASE + "/s3";
    public static final String ONEDRIVE_BASE = API_BASE + "/onedrive";
    public static final String MIGRATION_BASE= API_BASE + "/migration";

    public static final String SUCCESS = "Operation completed successfully";
    public static final String MIGRATION_S3_TO_OD    = "/s3-to-onedrive";
    public static final String MIGRATION_OD_TO_S3    = "/onedrive-to-s3";
    public static final String MIGRATION_O365_GMAIL  = "/o365-to-gmail";
}
