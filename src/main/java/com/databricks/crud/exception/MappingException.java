package com.databricks.crud.exception;

/**
 * Exception thrown when there are issues with entity-to-table mapping.
 * This includes missing annotations, type mismatches, and invalid configurations.
 */
public class MappingException extends DatabricksException {

    private final Class<?> entityClass;

    public MappingException(String message) {
        super("MAPPING_ERROR", message);
        this.entityClass = null;
    }

    public MappingException(String message, Class<?> entityClass) {
        super("MAPPING_ERROR", message);
        this.entityClass = entityClass;
    }

    public MappingException(String message, Throwable cause) {
        super("MAPPING_ERROR", message, cause);
        this.entityClass = null;
    }

    public MappingException(String message, Class<?> entityClass, Throwable cause) {
        super("MAPPING_ERROR", message, cause);
        this.entityClass = entityClass;
    }

    public Class<?> getEntityClass() {
        return entityClass;
    }

    /**
     * Create exception for missing table annotation.
     */
    public static MappingException missingTableAnnotation(Class<?> entityClass) {
        return new MappingException(
            "Entity class " + entityClass.getName() + " is missing @DatabricksTable annotation",
            entityClass
        );
    }

    /**
     * Create exception for missing primary key.
     */
    public static MappingException missingPrimaryKey(Class<?> entityClass) {
        return new MappingException(
            "Entity class " + entityClass.getName() + " has no field annotated with @DatabricksId",
            entityClass
        );
    }

    /**
     * Create exception for type mismatch.
     */
    public static MappingException typeMismatch(String fieldName, Class<?> expected, Class<?> actual) {
        return new MappingException(
            String.format("Type mismatch for field '%s': expected %s, got %s",
                fieldName, expected.getName(), actual.getName())
        );
    }

    /**
     * Create exception for invalid field configuration.
     */
    public static MappingException invalidFieldConfiguration(String fieldName, String reason) {
        return new MappingException("Invalid configuration for field '" + fieldName + "': " + reason);
    }
}
