package com.databricks.crud.delta;

import java.time.Instant;
import java.util.Map;

/**
 * Represents a table history entry from DESCRIBE HISTORY.
 */
public record TableHistory(
    long version,
    Instant timestamp,
    String userId,
    String userName,
    String operation,
    Map<String, String> operationParameters,
    Map<String, String> operationMetrics,
    String isolationLevel,
    boolean isBlindAppend,
    String clusterInfo,
    String notebook,
    String job
) {
    /**
     * Creates a TableHistory from a result map.
     */
    @SuppressWarnings("unchecked")
    public static TableHistory fromMap(Map<String, Object> map) {
        return new TableHistory(
            ((Number) map.get("version")).longValue(),
            map.get("timestamp") instanceof java.sql.Timestamp ts ? ts.toInstant() : null,
            (String) map.get("userId"),
            (String) map.get("userName"),
            (String) map.get("operation"),
            (Map<String, String>) map.get("operationParameters"),
            (Map<String, String>) map.get("operationMetrics"),
            (String) map.get("isolationLevel"),
            Boolean.TRUE.equals(map.get("isBlindAppend")),
            (String) map.get("clusterInfo"),
            (String) map.get("notebook"),
            (String) map.get("job")
        );
    }
}
