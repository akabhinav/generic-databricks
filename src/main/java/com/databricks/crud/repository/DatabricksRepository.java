package com.databricks.crud.repository;

/**
 * Main repository interface combining all repository capabilities.
 * Extends CrudRepository, BatchRepository, and QueryRepository.
 *
 * @param <T>  the entity type
 * @param <ID> the primary key type
 */
public interface DatabricksRepository<T, ID> extends
        CrudRepository<T, ID>,
        BatchRepository<T, ID>,
        QueryRepository<T, ID> {

    /**
     * Returns the entity class managed by this repository.
     *
     * @return the entity class
     */
    Class<T> getEntityClass();

    /**
     * Returns the ID class for this repository.
     *
     * @return the ID class
     */
    Class<ID> getIdClass();

    /**
     * Returns the table name for this repository.
     *
     * @return the fully qualified table name (catalog.schema.table)
     */
    String getTableName();

    /**
     * Refreshes an entity from the database.
     *
     * @param entity the entity to refresh
     * @return the refreshed entity
     */
    T refresh(T entity);

    /**
     * Detaches an entity from any caching/tracking.
     *
     * @param entity the entity to detach
     */
    void detach(T entity);

    /**
     * Clears any cached entities.
     */
    void clear();

    /**
     * Flushes any pending changes to the database.
     */
    void flush();
}
