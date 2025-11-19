package com.databricks.crud.repository;

import com.databricks.crud.query.QueryBuilder;
import com.databricks.crud.query.Specification;

import java.util.List;
import java.util.Optional;

/**
 * Interface for complex query operations.
 * Provides methods for dynamic queries, specifications, and pagination.
 *
 * @param <T>  the entity type
 * @param <ID> the primary key type
 */
public interface QueryRepository<T, ID> {

    /**
     * Finds entities matching the given specification.
     *
     * @param spec the specification
     * @return list of matching entities
     */
    List<T> findAll(Specification<T> spec);

    /**
     * Finds a single entity matching the specification.
     *
     * @param spec the specification
     * @return an Optional containing the entity, or empty if not found
     */
    Optional<T> findOne(Specification<T> spec);

    /**
     * Counts entities matching the specification.
     *
     * @param spec the specification
     * @return the count of matching entities
     */
    long count(Specification<T> spec);

    /**
     * Checks if any entity matches the specification.
     *
     * @param spec the specification
     * @return true if any entity matches
     */
    boolean exists(Specification<T> spec);

    /**
     * Deletes entities matching the specification.
     *
     * @param spec the specification
     * @return number of entities deleted
     */
    long delete(Specification<T> spec);

    /**
     * Finds entities with pagination.
     *
     * @param page the page number (0-based)
     * @param size the page size
     * @return page result containing entities and metadata
     */
    Page<T> findAll(int page, int size);

    /**
     * Finds entities with pagination and sorting.
     *
     * @param page the page number (0-based)
     * @param size the page size
     * @param sort the sort specification
     * @return page result containing entities and metadata
     */
    Page<T> findAll(int page, int size, Sort sort);

    /**
     * Finds entities matching the specification with pagination.
     *
     * @param spec the specification
     * @param page the page number (0-based)
     * @param size the page size
     * @return page result containing entities and metadata
     */
    Page<T> findAll(Specification<T> spec, int page, int size);

    /**
     * Finds entities matching the specification with pagination and sorting.
     *
     * @param spec the specification
     * @param page the page number (0-based)
     * @param size the page size
     * @param sort the sort specification
     * @return page result containing entities and metadata
     */
    Page<T> findAll(Specification<T> spec, int page, int size, Sort sort);

    /**
     * Creates a new query builder for this repository.
     *
     * @return a new QueryBuilder instance
     */
    QueryBuilder<T> query();

    /**
     * Executes a custom SQL query and maps results to entities.
     *
     * @param sql    the SQL query
     * @param params the query parameters
     * @return list of entities
     */
    List<T> findByQuery(String sql, Object... params);

    /**
     * Executes a custom SQL query and returns a single result.
     *
     * @param sql    the SQL query
     * @param params the query parameters
     * @return an Optional containing the entity, or empty if not found
     */
    Optional<T> findOneByQuery(String sql, Object... params);

    /**
     * Executes a custom SQL update/delete query.
     *
     * @param sql    the SQL query
     * @param params the query parameters
     * @return number of rows affected
     */
    int executeUpdate(String sql, Object... params);

    /**
     * Represents a page of results.
     */
    record Page<T>(
        List<T> content,
        int pageNumber,
        int pageSize,
        long totalElements,
        int totalPages,
        boolean hasNext,
        boolean hasPrevious
    ) {
        public static <T> Page<T> of(List<T> content, int pageNumber, int pageSize, long totalElements) {
            int totalPages = (int) Math.ceil((double) totalElements / pageSize);
            return new Page<>(
                content,
                pageNumber,
                pageSize,
                totalElements,
                totalPages,
                pageNumber < totalPages - 1,
                pageNumber > 0
            );
        }

        public static <T> Page<T> empty() {
            return new Page<>(List.of(), 0, 0, 0, 0, false, false);
        }
    }

    /**
     * Represents sort criteria.
     */
    record Sort(List<Order> orders) {

        public static Sort by(String... properties) {
            List<Order> orders = java.util.Arrays.stream(properties)
                .map(p -> new Order(p, Direction.ASC))
                .toList();
            return new Sort(orders);
        }

        public static Sort by(Direction direction, String... properties) {
            List<Order> orders = java.util.Arrays.stream(properties)
                .map(p -> new Order(p, direction))
                .toList();
            return new Sort(orders);
        }

        public static Sort by(Order... orders) {
            return new Sort(List.of(orders));
        }

        public Sort and(Sort other) {
            List<Order> combined = new java.util.ArrayList<>(this.orders);
            combined.addAll(other.orders);
            return new Sort(combined);
        }

        public record Order(String property, Direction direction) {
            public static Order asc(String property) {
                return new Order(property, Direction.ASC);
            }

            public static Order desc(String property) {
                return new Order(property, Direction.DESC);
            }
        }

        public enum Direction {
            ASC, DESC
        }
    }
}
