package com.poc.migration_poc.exception;

public class GmailException extends MigrationException{
    public GmailException(String message, Throwable cause) {
        super(message, "GMAIL_ERROR", cause);
    }
}
