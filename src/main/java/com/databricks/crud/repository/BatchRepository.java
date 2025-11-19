package com.databricks.crud.repository;

import java.util.List;

/**
 * Interface for batch operations.
 * Provides optimized methods for bulk data processing.
 *
 * @param <T>  the entity type
 * @param <ID> the primary key type
 */
public interface BatchRepository<T, ID> {

    /**
     * Saves multiple entities in a batch.
     *
     * @param entities the entities to save
     * @return list of saved entities
     */
    List<T> saveAll(Iterable<T> entities);

    /**
     * Saves multiple entities in a batch with custom batch size.
     *
     * @param entities  the entities to save
     * @param batchSize the batch size for processing
     * @return list of saved entities
     */
    List<T> saveAll(Iterable<T> entities, int batchSize);

    /**
     * Updates multiple entities in a batch.
     *
     * @param entities the entities to update
     * @return list of updated entities
     */
    List<T> updateAll(Iterable<T> entities);

    /**
     * Updates multiple entities in a batch with custom batch size.
     *
     * @param entities  the entities to update
     * @param batchSize the batch size for processing
     * @return list of updated entities
     */
    List<T> updateAll(Iterable<T> entities, int batchSize);

    /**
     * Saves or updates multiple entities in a batch.
     *
     * @param entities the entities to save or update
     * @return list of saved/updated entities
     */
    List<T> saveOrUpdateAll(Iterable<T> entities);

    /**
     * Deletes multiple entities by their primary keys.
     *
     * @param ids the primary keys
     * @return number of entities deleted
     */
    long deleteAllById(Iterable<ID> ids);

    /**
     * Deletes multiple entities.
     *
     * @param entities the entities to delete
     * @return number of entities deleted
     */
    long deleteAll(Iterable<T> entities);

    /**
     * Performs a batch insert with INSERT INTO ... VALUES syntax.
     * More efficient for large datasets.
     *
     * @param entities the entities to insert
     * @return number of rows inserted
     */
    int batchInsert(List<T> entities);

    /**
     * Performs a batch insert with custom batch size.
     *
     * @param entities  the entities to insert
     * @param batchSize the batch size for processing
     * @return number of rows inserted
     */
    int batchInsert(List<T> entities, int batchSize);

    /**
     * Performs a batch update.
     *
     * @param entities the entities to update
     * @return number of rows updated
     */
    int batchUpdate(List<T> entities);

    /**
     * Performs a batch delete.
     *
     * @param ids the primary keys to delete
     * @return number of rows deleted
     */
    int batchDelete(List<ID> ids);
}
