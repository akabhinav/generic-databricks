package com.databricks.crud.exception;

import java.util.List;
import java.util.Map;

/**
 * Exception thrown when batch operations partially fail.
 * Contains information about which operations succeeded and which failed.
 */
public class BatchOperationException extends DatabricksException {

    private final int totalOperations;
    private final int successCount;
    private final int failureCount;
    private final List<BatchFailure> failures;

    public BatchOperationException(int totalOperations, int successCount, List<BatchFailure> failures) {
        super("BATCH_OPERATION_ERROR",
            String.format("Batch operation partially failed: %d/%d operations failed",
                failures.size(), totalOperations));
        this.totalOperations = totalOperations;
        this.successCount = successCount;
        this.failureCount = failures.size();
        this.failures = failures;
    }

    public int getTotalOperations() {
        return totalOperations;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public int getFailureCount() {
        return failureCount;
    }

    public List<BatchFailure> getFailures() {
        return failures;
    }

    /**
     * Represents a single failure in a batch operation.
     */
    public record BatchFailure(
        int index,
        Object entity,
        String errorMessage,
        Throwable cause
    ) {
        public BatchFailure(int index, Object entity, String errorMessage) {
            this(index, entity, errorMessage, null);
        }
    }
}
