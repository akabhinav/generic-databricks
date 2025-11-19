package com.databricks.crud.exception;

/**
 * Exception thrown when there are issues with Databricks connection.
 * This includes authentication failures, network issues, and connection pool exhaustion.
 */
public class ConnectionException extends DatabricksException {

    public ConnectionException(String message) {
        super("CONNECTION_ERROR", message);
    }

    public ConnectionException(String message, Throwable cause) {
        super("CONNECTION_ERROR", message, cause);
    }

    /**
     * Create exception for authentication failure.
     */
    public static ConnectionException authenticationFailed(String details) {
        return new ConnectionException("Authentication failed: " + details);
    }

    /**
     * Create exception for connection timeout.
     */
    public static ConnectionException timeout(String details) {
        return new ConnectionException("Connection timeout: " + details);
    }

    /**
     * Create exception for connection pool exhaustion.
     */
    public static ConnectionException poolExhausted() {
        return new ConnectionException("Connection pool exhausted. No available connections.");
    }

    /**
     * Create exception for network issues.
     */
    public static ConnectionException networkError(String details, Throwable cause) {
        return new ConnectionException("Network error: " + details, cause);
    }
}
