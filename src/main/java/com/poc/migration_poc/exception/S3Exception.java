package com.poc.migration_poc.exception;

public class S3Exception extends MigrationException{
    public S3Exception(String message, Throwable cause) {
        super(message, "S3_ERROR", cause);
    }
}
