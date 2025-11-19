package com.databricks.crud.exception;

/**
 * Exception thrown when an optimistic locking conflict occurs.
 * This happens when another transaction has modified the entity since it was read.
 */
public class OptimisticLockException extends DatabricksException {

    private final Class<?> entityClass;
    private final Object id;
    private final Object expectedVersion;
    private final Object actualVersion;

    public OptimisticLockException(Class<?> entityClass, Object id, Object expectedVersion, Object actualVersion) {
        super("OPTIMISTIC_LOCK_ERROR",
            String.format("Optimistic lock failed for %s with id %s. Expected version: %s, actual version: %s",
                entityClass.getSimpleName(), id, expectedVersion, actualVersion));
        this.entityClass = entityClass;
        this.id = id;
        this.expectedVersion = expectedVersion;
        this.actualVersion = actualVersion;
    }

    public OptimisticLockException(Class<?> entityClass, Object id) {
        super("OPTIMISTIC_LOCK_ERROR",
            String.format("Optimistic lock failed for %s with id %s. Entity was modified by another transaction.",
                entityClass.getSimpleName(), id));
        this.entityClass = entityClass;
        this.id = id;
        this.expectedVersion = null;
        this.actualVersion = null;
    }

    public Class<?> getEntityClass() {
        return entityClass;
    }

    public Object getId() {
        return id;
    }

    public Object getExpectedVersion() {
        return expectedVersion;
    }

    public Object getActualVersion() {
        return actualVersion;
    }
}
