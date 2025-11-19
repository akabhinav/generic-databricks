package com.databricks.crud.query;

import com.databricks.crud.entity.EntityMetadata;

import java.util.*;

/**
 * Builder for creating query criteria.
 * Provides methods for building type-safe SQL predicates.
 */
public class CriteriaBuilder {

    private final EntityMetadata metadata;
    private final Map<String, Object> parameters = new HashMap<>();
    private int parameterIndex = 0;

    public CriteriaBuilder(EntityMetadata metadata) {
        this.metadata = metadata;
    }

    /**
     * Creates an equals condition.
     */
    public String equal(String column, Object value) {
        String paramName = nextParam();
        parameters.put(paramName, value);
        return getColumnName(column) + " = #{" + paramName + "}";
    }

    /**
     * Creates a not equals condition.
     */
    public String notEqual(String column, Object value) {
        String paramName = nextParam();
        parameters.put(paramName, value);
        return getColumnName(column) + " <> #{" + paramName + "}";
    }

    /**
     * Creates a greater than condition.
     */
    public String greaterThan(String column, Object value) {
        String paramName = nextParam();
        parameters.put(paramName, value);
        return getColumnName(column) + " > #{" + paramName + "}";
    }

    /**
     * Creates a greater than or equal condition.
     */
    public String greaterThanOrEqual(String column, Object value) {
        String paramName = nextParam();
        parameters.put(paramName, value);
        return getColumnName(column) + " >= #{" + paramName + "}";
    }

    /**
     * Creates a less than condition.
     */
    public String lessThan(String column, Object value) {
        String paramName = nextParam();
        parameters.put(paramName, value);
        return getColumnName(column) + " < #{" + paramName + "}";
    }

    /**
     * Creates a less than or equal condition.
     */
    public String lessThanOrEqual(String column, Object value) {
        String paramName = nextParam();
        parameters.put(paramName, value);
        return getColumnName(column) + " <= #{" + paramName + "}";
    }

    /**
     * Creates a BETWEEN condition.
     */
    public String between(String column, Object lower, Object upper) {
        String param1 = nextParam();
        String param2 = nextParam();
        parameters.put(param1, lower);
        parameters.put(param2, upper);
        return getColumnName(column) + " BETWEEN #{" + param1 + "} AND #{" + param2 + "}";
    }

    /**
     * Creates a LIKE condition.
     */
    public String like(String column, String pattern) {
        String paramName = nextParam();
        parameters.put(paramName, pattern);
        return getColumnName(column) + " LIKE #{" + paramName + "}";
    }

    /**
     * Creates a starts with condition.
     */
    public String startsWith(String column, String prefix) {
        return like(column, prefix + "%");
    }

    /**
     * Creates an ends with condition.
     */
    public String endsWith(String column, String suffix) {
        return like(column, "%" + suffix);
    }

    /**
     * Creates a contains condition.
     */
    public String contains(String column, String value) {
        return like(column, "%" + value + "%");
    }

    /**
     * Creates an IN condition.
     */
    public String in(String column, Collection<?> values) {
        if (values.isEmpty()) {
            return "1=0";
        }
        List<String> paramNames = new ArrayList<>();
        for (Object value : values) {
            String paramName = nextParam();
            parameters.put(paramName, value);
            paramNames.add("#{" + paramName + "}");
        }
        return getColumnName(column) + " IN (" + String.join(", ", paramNames) + ")";
    }

    /**
     * Creates a NOT IN condition.
     */
    public String notIn(String column, Collection<?> values) {
        if (values.isEmpty()) {
            return "1=1";
        }
        List<String> paramNames = new ArrayList<>();
        for (Object value : values) {
            String paramName = nextParam();
            parameters.put(paramName, value);
            paramNames.add("#{" + paramName + "}");
        }
        return getColumnName(column) + " NOT IN (" + String.join(", ", paramNames) + ")";
    }

    /**
     * Creates an IS NULL condition.
     */
    public String isNull(String column) {
        return getColumnName(column) + " IS NULL";
    }

    /**
     * Creates an IS NOT NULL condition.
     */
    public String isNotNull(String column) {
        return getColumnName(column) + " IS NOT NULL";
    }

    /**
     * Gets the collected parameters.
     */
    public Map<String, Object> getParameters() {
        return Collections.unmodifiableMap(parameters);
    }

    /**
     * Gets the actual column name, converting field name if needed.
     */
    private String getColumnName(String fieldOrColumn) {
        return metadata.getColumnByFieldName(fieldOrColumn)
            .map(col -> col.columnName())
            .orElse(fieldOrColumn);
    }

    private String nextParam() {
        return "param" + (parameterIndex++);
    }
}
