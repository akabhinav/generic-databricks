package com.databricks.crud.exception;

/**
 * Base exception for all Databricks CRUD operations.
 * All custom exceptions in this library extend from this class.
 */
public class DatabricksException extends RuntimeException {

    private final String errorCode;

    public DatabricksException(String message) {
        super(message);
        this.errorCode = "DATABRICKS_ERROR";
    }

    public DatabricksException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = "DATABRICKS_ERROR";
    }

    public DatabricksException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public DatabricksException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
