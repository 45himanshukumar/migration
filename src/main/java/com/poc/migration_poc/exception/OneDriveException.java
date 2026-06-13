package com.poc.migration_poc.exception;

public class OneDriveException extends MigrationException {
    public OneDriveException(String message, Throwable cause) {
        super(message, "ONEDRIVE_ERROR", cause);
    }
}
