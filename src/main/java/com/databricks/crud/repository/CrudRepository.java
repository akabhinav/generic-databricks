package com.databricks.crud.repository;

import java.util.List;
import java.util.Optional;

/**
 * Base interface for CRUD operations.
 * Provides standard create, read, update, and delete operations.
 *
 * @param <T>  the entity type
 * @param <ID> the primary key type
 */
public interface CrudRepository<T, ID> {

    /**
     * Saves a new entity.
     *
     * @param entity the entity to save
     * @return the saved entity with generated ID (if applicable)
     */
    T save(T entity);

    /**
     * Updates an existing entity.
     *
     * @param entity the entity to update
     * @return the updated entity
     */
    T update(T entity);

    /**
     * Saves or updates an entity based on whether it already exists.
     *
     * @param entity the entity to save or update
     * @return the saved/updated entity
     */
    T saveOrUpdate(T entity);

    /**
     * Finds an entity by its primary key.
     *
     * @param id the primary key
     * @return an Optional containing the entity, or empty if not found
     */
    Optional<T> findById(ID id);

    /**
     * Finds an entity by its primary key, throwing an exception if not found.
     *
     * @param id the primary key
     * @return the entity
     * @throws com.databricks.crud.exception.EntityNotFoundException if not found
     */
    T getById(ID id);

    /**
     * Checks if an entity exists with the given primary key.
     *
     * @param id the primary key
     * @return true if exists, false otherwise
     */
    boolean existsById(ID id);

    /**
     * Finds all entities.
     *
     * @return list of all entities
     */
    List<T> findAll();

    /**
     * Finds all entities by their primary keys.
     *
     * @param ids the primary keys
     * @return list of found entities
     */
    List<T> findAllById(Iterable<ID> ids);

    /**
     * Counts all entities.
     *
     * @return the total count
     */
    long count();

    /**
     * Deletes an entity by its primary key.
     *
     * @param id the primary key
     * @return true if deleted, false if not found
     */
    boolean deleteById(ID id);

    /**
     * Deletes an entity.
     *
     * @param entity the entity to delete
     * @return true if deleted, false if not found
     */
    boolean delete(T entity);

    /**
     * Deletes all entities.
     *
     * @return the number of entities deleted
     */
    long deleteAll();
}
