package com.databricks.crud.exception;

/**
 * Exception thrown when an entity is not found in the database.
 */
public class EntityNotFoundException extends DatabricksException {

    private final Class<?> entityClass;
    private final Object id;

    public EntityNotFoundException(Class<?> entityClass, Object id) {
        super("ENTITY_NOT_FOUND",
            String.format("Entity of type %s with id %s not found", entityClass.getSimpleName(), id));
        this.entityClass = entityClass;
        this.id = id;
    }

    public EntityNotFoundException(String message) {
        super("ENTITY_NOT_FOUND", message);
        this.entityClass = null;
        this.id = null;
    }

    public Class<?> getEntityClass() {
        return entityClass;
    }

    public Object getId() {
        return id;
    }
}
