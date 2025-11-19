package com.databricks.crud.exception;

/**
 * Exception thrown when there are transaction management issues.
 */
public class TransactionException extends DatabricksException {

    public TransactionException(String message) {
        super("TRANSACTION_ERROR", message);
    }

    public TransactionException(String message, Throwable cause) {
        super("TRANSACTION_ERROR", message, cause);
    }

    /**
     * Create exception for transaction timeout.
     */
    public static TransactionException timeout() {
        return new TransactionException("Transaction timeout exceeded");
    }

    /**
     * Create exception for rollback failure.
     */
    public static TransactionException rollbackFailed(Throwable cause) {
        return new TransactionException("Failed to rollback transaction", cause);
    }

    /**
     * Create exception for commit failure.
     */
    public static TransactionException commitFailed(Throwable cause) {
        return new TransactionException("Failed to commit transaction", cause);
    }

    /**
     * Create exception for nested transaction error.
     */
    public static TransactionException nestedNotSupported() {
        return new TransactionException("Nested transactions are not supported");
    }
}
