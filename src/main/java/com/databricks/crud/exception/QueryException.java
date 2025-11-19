package com.databricks.crud.exception;

/**
 * Exception thrown when there are issues executing SQL queries.
 * This includes syntax errors, constraint violations, and execution failures.
 */
public class QueryException extends DatabricksException {

    private final String sql;

    public QueryException(String message) {
        super("QUERY_ERROR", message);
        this.sql = null;
    }

    public QueryException(String message, Throwable cause) {
        super("QUERY_ERROR", message, cause);
        this.sql = null;
    }

    public QueryException(String message, String sql) {
        super("QUERY_ERROR", message);
        this.sql = sql;
    }

    public QueryException(String message, String sql, Throwable cause) {
        super("QUERY_ERROR", message, cause);
        this.sql = sql;
    }

    public String getSql() {
        return sql;
    }

    /**
     * Create exception for SQL syntax error.
     */
    public static QueryException syntaxError(String sql, Throwable cause) {
        return new QueryException("SQL syntax error", sql, cause);
    }

    /**
     * Create exception for constraint violation.
     */
    public static QueryException constraintViolation(String constraint, String sql) {
        return new QueryException("Constraint violation: " + constraint, sql);
    }

    /**
     * Create exception for query timeout.
     */
    public static QueryException timeout(String sql) {
        return new QueryException("Query execution timeout", sql);
    }

    /**
     * Create exception for invalid parameter.
     */
    public static QueryException invalidParameter(String paramName, String details) {
        return new QueryException("Invalid parameter '" + paramName + "': " + details);
    }
}
