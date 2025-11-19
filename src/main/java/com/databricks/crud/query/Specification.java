package com.databricks.crud.query;

import java.util.Map;

/**
 * Specification interface for creating dynamic queries.
 * Implementations define conditions that filter query results.
 *
 * @param <T> the entity type
 */
@FunctionalInterface
public interface Specification<T> {

    /**
     * Creates a SQL predicate for this specification.
     *
     * @param builder the criteria builder
     * @return the SQL predicate string
     */
    String toPredicate(CriteriaBuilder builder);

    /**
     * Returns the parameters for this specification.
     *
     * @return map of parameter names to values
     */
    default Map<String, Object> getParameters() {
        return Map.of();
    }

    /**
     * Combines this specification with another using AND.
     */
    default Specification<T> and(Specification<T> other) {
        if (other == null) return this;
        return (builder) -> "(" + this.toPredicate(builder) + " AND " + other.toPredicate(builder) + ")";
    }

    /**
     * Combines this specification with another using OR.
     */
    default Specification<T> or(Specification<T> other) {
        if (other == null) return this;
        return (builder) -> "(" + this.toPredicate(builder) + " OR " + other.toPredicate(builder) + ")";
    }

    /**
     * Negates this specification.
     */
    default Specification<T> not() {
        return (builder) -> "NOT (" + this.toPredicate(builder) + ")";
    }

    /**
     * Creates a specification that always matches.
     */
    static <T> Specification<T> all() {
        return (builder) -> "1=1";
    }

    /**
     * Creates a specification that never matches.
     */
    static <T> Specification<T> none() {
        return (builder) -> "1=0";
    }

    /**
     * Creates a specification from raw SQL.
     */
    static <T> Specification<T> where(String sql) {
        return (builder) -> sql;
    }

    /**
     * Creates a specification from raw SQL with parameters.
     */
    static <T> Specification<T> where(String sql, Map<String, Object> params) {
        return new Specification<T>() {
            @Override
            public String toPredicate(CriteriaBuilder builder) {
                return sql;
            }

            @Override
            public Map<String, Object> getParameters() {
                return params;
            }
        };
    }
}
