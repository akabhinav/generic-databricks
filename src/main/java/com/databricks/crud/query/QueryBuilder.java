package com.databricks.crud.query;

import com.databricks.crud.entity.EntityMetadata;
import com.databricks.crud.repository.QueryRepository.Sort;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Fluent API for building queries.
 *
 * @param <T> the entity type
 */
public class QueryBuilder<T> {

    private final EntityMetadata metadata;
    private final List<String> selectColumns = new ArrayList<>();
    private final List<String> conditions = new ArrayList<>();
    private final List<String> groupByColumns = new ArrayList<>();
    private final List<String> havingConditions = new ArrayList<>();
    private final List<String> orderByColumns = new ArrayList<>();
    private final List<JoinClause> joins = new ArrayList<>();
    private final List<String> ctes = new ArrayList<>();
    private final Map<String, Object> parameters = new HashMap<>();

    private Integer limit;
    private Integer offset;
    private boolean distinct = false;
    private int parameterIndex = 0;

    public QueryBuilder(EntityMetadata metadata) {
        this.metadata = metadata;
    }

    /**
     * Adds SELECT columns. If not called, selects all columns.
     */
    public QueryBuilder<T> select(String... columns) {
        selectColumns.addAll(Arrays.asList(columns));
        return this;
    }

    /**
     * Adds DISTINCT to the query.
     */
    public QueryBuilder<T> distinct() {
        this.distinct = true;
        return this;
    }

    /**
     * Adds a WHERE condition.
     */
    public QueryBuilder<T> where(String condition) {
        conditions.add(condition);
        return this;
    }

    /**
     * Adds WHERE with equals condition.
     */
    public QueryBuilder<T> whereEqual(String column, Object value) {
        String param = nextParam();
        parameters.put(param, value);
        conditions.add(column + " = #{" + param + "}");
        return this;
    }

    /**
     * Adds WHERE with LIKE condition.
     */
    public QueryBuilder<T> whereLike(String column, String pattern) {
        String param = nextParam();
        parameters.put(param, pattern);
        conditions.add(column + " LIKE #{" + param + "}");
        return this;
    }

    /**
     * Adds WHERE with IN condition.
     */
    public QueryBuilder<T> whereIn(String column, Collection<?> values) {
        if (values.isEmpty()) {
            conditions.add("1=0");
            return this;
        }
        List<String> params = new ArrayList<>();
        for (Object value : values) {
            String param = nextParam();
            parameters.put(param, value);
            params.add("#{" + param + "}");
        }
        conditions.add(column + " IN (" + String.join(", ", params) + ")");
        return this;
    }

    /**
     * Adds WHERE with BETWEEN condition.
     */
    public QueryBuilder<T> whereBetween(String column, Object lower, Object upper) {
        String param1 = nextParam();
        String param2 = nextParam();
        parameters.put(param1, lower);
        parameters.put(param2, upper);
        conditions.add(column + " BETWEEN #{" + param1 + "} AND #{" + param2 + "}");
        return this;
    }

    /**
     * Adds WHERE IS NULL condition.
     */
    public QueryBuilder<T> whereNull(String column) {
        conditions.add(column + " IS NULL");
        return this;
    }

    /**
     * Adds WHERE IS NOT NULL condition.
     */
    public QueryBuilder<T> whereNotNull(String column) {
        conditions.add(column + " IS NOT NULL");
        return this;
    }

    /**
     * Adds a JOIN clause.
     */
    public QueryBuilder<T> join(String table, String condition) {
        joins.add(new JoinClause(JoinType.INNER, table, condition));
        return this;
    }

    /**
     * Adds a LEFT JOIN clause.
     */
    public QueryBuilder<T> leftJoin(String table, String condition) {
        joins.add(new JoinClause(JoinType.LEFT, table, condition));
        return this;
    }

    /**
     * Adds a RIGHT JOIN clause.
     */
    public QueryBuilder<T> rightJoin(String table, String condition) {
        joins.add(new JoinClause(JoinType.RIGHT, table, condition));
        return this;
    }

    /**
     * Adds a FULL JOIN clause.
     */
    public QueryBuilder<T> fullJoin(String table, String condition) {
        joins.add(new JoinClause(JoinType.FULL, table, condition));
        return this;
    }

    /**
     * Adds GROUP BY columns.
     */
    public QueryBuilder<T> groupBy(String... columns) {
        groupByColumns.addAll(Arrays.asList(columns));
        return this;
    }

    /**
     * Adds a HAVING condition.
     */
    public QueryBuilder<T> having(String condition) {
        havingConditions.add(condition);
        return this;
    }

    /**
     * Adds ORDER BY columns.
     */
    public QueryBuilder<T> orderBy(String... columns) {
        orderByColumns.addAll(Arrays.asList(columns));
        return this;
    }

    /**
     * Adds ORDER BY with direction.
     */
    public QueryBuilder<T> orderBy(String column, Sort.Direction direction) {
        orderByColumns.add(column + " " + direction.name());
        return this;
    }

    /**
     * Adds ORDER BY ascending.
     */
    public QueryBuilder<T> orderByAsc(String column) {
        orderByColumns.add(column + " ASC");
        return this;
    }

    /**
     * Adds ORDER BY descending.
     */
    public QueryBuilder<T> orderByDesc(String column) {
        orderByColumns.add(column + " DESC");
        return this;
    }

    /**
     * Sets the LIMIT.
     */
    public QueryBuilder<T> limit(int limit) {
        this.limit = limit;
        return this;
    }

    /**
     * Sets the OFFSET.
     */
    public QueryBuilder<T> offset(int offset) {
        this.offset = offset;
        return this;
    }

    /**
     * Adds a Common Table Expression (CTE).
     */
    public QueryBuilder<T> with(String name, String query) {
        ctes.add(name + " AS (" + query + ")");
        return this;
    }

    /**
     * Adds a parameter value.
     */
    public QueryBuilder<T> param(String name, Object value) {
        parameters.put(name, value);
        return this;
    }

    /**
     * Builds the SQL query.
     */
    public String build() {
        StringBuilder sql = new StringBuilder();

        // CTEs
        if (!ctes.isEmpty()) {
            sql.append("WITH ").append(String.join(", ", ctes)).append(" ");
        }

        // SELECT
        sql.append("SELECT ");
        if (distinct) {
            sql.append("DISTINCT ");
        }
        if (selectColumns.isEmpty()) {
            sql.append(metadata.getSelectColumns());
        } else {
            sql.append(String.join(", ", selectColumns));
        }

        // FROM
        sql.append(" FROM ").append(metadata.getFullTableName());

        // JOINs
        for (JoinClause join : joins) {
            sql.append(" ").append(join.type().sql()).append(" JOIN ")
               .append(join.table()).append(" ON ").append(join.condition());
        }

        // WHERE
        if (!conditions.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", conditions));
        } else if (metadata.softDelete()) {
            sql.append(" WHERE ").append(metadata.softDeleteColumn()).append(" = false");
        }

        // GROUP BY
        if (!groupByColumns.isEmpty()) {
            sql.append(" GROUP BY ").append(String.join(", ", groupByColumns));
        }

        // HAVING
        if (!havingConditions.isEmpty()) {
            sql.append(" HAVING ").append(String.join(" AND ", havingConditions));
        }

        // ORDER BY
        if (!orderByColumns.isEmpty()) {
            sql.append(" ORDER BY ").append(String.join(", ", orderByColumns));
        }

        // LIMIT and OFFSET
        if (limit != null) {
            sql.append(" LIMIT ").append(limit);
        }
        if (offset != null) {
            sql.append(" OFFSET ").append(offset);
        }

        return sql.toString();
    }

    /**
     * Gets the parameters map.
     */
    public Map<String, Object> getParameters() {
        return Collections.unmodifiableMap(parameters);
    }

    private String nextParam() {
        return "p" + (parameterIndex++);
    }

    private enum JoinType {
        INNER("INNER"),
        LEFT("LEFT"),
        RIGHT("RIGHT"),
        FULL("FULL OUTER");

        private final String sql;

        JoinType(String sql) {
            this.sql = sql;
        }

        public String sql() {
            return sql;
        }
    }

    private record JoinClause(JoinType type, String table, String condition) {}
}
