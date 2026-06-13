package com.poc.migration_poc.exception;

public class MigrationException extends RuntimeException{
    private final String errorCode;

    public MigrationException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public MigrationException(String message, String errorCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() { return errorCode; }
}
