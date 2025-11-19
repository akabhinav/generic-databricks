package com.databricks.crud.exception;

/**
 * Exception thrown for Delta Lake specific operation failures.
 */
public class DeltaLakeException extends DatabricksException {

    public DeltaLakeException(String message) {
        super("DELTA_LAKE_ERROR", message);
    }

    public DeltaLakeException(String message, Throwable cause) {
        super("DELTA_LAKE_ERROR", message, cause);
    }

    /**
     * Create exception for invalid version.
     */
    public static DeltaLakeException invalidVersion(long version) {
        return new DeltaLakeException("Invalid table version: " + version);
    }

    /**
     * Create exception for time travel beyond retention.
     */
    public static DeltaLakeException versionNotRetained(long version) {
        return new DeltaLakeException(
            "Version " + version + " is not available. It may have been vacuumed.");
    }

    /**
     * Create exception for merge conflict.
     */
    public static DeltaLakeException mergeConflict(String details) {
        return new DeltaLakeException("Merge conflict: " + details);
    }

    /**
     * Create exception for optimize failure.
     */
    public static DeltaLakeException optimizeFailed(String tableName, Throwable cause) {
        return new DeltaLakeException("Failed to optimize table: " + tableName, cause);
    }

    /**
     * Create exception for vacuum failure.
     */
    public static DeltaLakeException vacuumFailed(String tableName, Throwable cause) {
        return new DeltaLakeException("Failed to vacuum table: " + tableName, cause);
    }
}
