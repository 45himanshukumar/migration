package com.poc.migration_poc.exception;

public class TokenException extends MigrationException{
    public TokenException(String message) {
        super(message, "TOKEN_ERROR");
    }
}
