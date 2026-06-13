package com.poc.migration_poc.constant;

public  final class MigrationConstants {
    private MigrationConstants() {}

    public static final int    UPLOAD_CHUNK_SIZE    = 4 * 1024 * 1024; // 4 MB
    public static final String DEFAULT_OD_FOLDER   = "Migration";
    public static final String DEFAULT_S3_PREFIX   = "";
    public static final int    MAX_RETRY_ATTEMPTS  = 3;
}
