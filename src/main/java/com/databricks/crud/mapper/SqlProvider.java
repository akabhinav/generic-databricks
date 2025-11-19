package com.databricks.crud.mapper;

import com.databricks.crud.entity.ColumnMetadata;
import com.databricks.crud.entity.EntityMetadata;
import org.apache.ibatis.builder.annotation.ProviderContext;
import org.apache.ibatis.jdbc.SQL;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * SQL provider for dynamic SQL generation using MyBatis annotations.
 */
public class SqlProvider {

    /**
     * Generates SELECT SQL for finding by ID.
     */
    public static String selectById(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");

        return new SQL()
            .SELECT(metadata.getSelectColumns())
            .FROM(metadata.getFullTableName())
            .WHERE(buildPrimaryKeyCondition(metadata))
            .toString();
    }

    /**
     * Generates SELECT SQL for finding all entities.
     */
    public static String selectAll(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");

        SQL sql = new SQL()
            .SELECT(metadata.getSelectColumns())
            .FROM(metadata.getFullTableName());

        // Handle soft delete
        if (metadata.softDelete()) {
            sql.WHERE(metadata.softDeleteColumn() + " = false");
        }

        return sql.toString();
    }

    /**
     * Generates INSERT SQL.
     */
    public static String insert(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");
        List<ColumnMetadata> insertColumns = metadata.getInsertableColumns();

        String columns = insertColumns.stream()
            .map(ColumnMetadata::columnName)
            .collect(Collectors.joining(", "));

        String values = insertColumns.stream()
            .map(col -> "#{entity." + col.fieldName() + "}")
            .collect(Collectors.joining(", "));

        return new SQL()
            .INSERT_INTO(metadata.getFullTableName())
            .INTO_COLUMNS(columns)
            .INTO_VALUES(values)
            .toString();
    }

    /**
     * Generates UPDATE SQL.
     */
    public static String update(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");
        List<ColumnMetadata> updateColumns = metadata.getUpdatableColumns();

        SQL sql = new SQL().UPDATE(metadata.getFullTableName());

        for (ColumnMetadata col : updateColumns) {
            sql.SET(col.columnName() + " = #{entity." + col.fieldName() + "}");
        }

        // Handle version column
        if (metadata.versioningEnabled()) {
            metadata.getVersionColumn().ifPresent(versionCol ->
                sql.SET(versionCol.columnName() + " = " + versionCol.columnName() + " + 1")
            );
        }

        sql.WHERE(buildPrimaryKeyConditionWithEntity(metadata));

        // Add optimistic lock check
        if (metadata.versioningEnabled()) {
            metadata.getVersionColumn().ifPresent(versionCol ->
                sql.AND().WHERE(versionCol.columnName() + " = #{entity." + versionCol.fieldName() + "}")
            );
        }

        return sql.toString();
    }

    /**
     * Generates DELETE SQL.
     */
    public static String deleteById(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");

        if (metadata.softDelete()) {
            return new SQL()
                .UPDATE(metadata.getFullTableName())
                .SET(metadata.softDeleteColumn() + " = true")
                .WHERE(buildPrimaryKeyCondition(metadata))
                .toString();
        }

        return new SQL()
            .DELETE_FROM(metadata.getFullTableName())
            .WHERE(buildPrimaryKeyCondition(metadata))
            .toString();
    }

    /**
     * Generates DELETE ALL SQL.
     */
    public static String deleteAll(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");

        if (metadata.softDelete()) {
            return new SQL()
                .UPDATE(metadata.getFullTableName())
                .SET(metadata.softDeleteColumn() + " = true")
                .toString();
        }

        return new SQL()
            .DELETE_FROM(metadata.getFullTableName())
            .toString();
    }

    /**
     * Generates COUNT SQL.
     */
    public static String count(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");

        SQL sql = new SQL()
            .SELECT("COUNT(*)")
            .FROM(metadata.getFullTableName());

        if (metadata.softDelete()) {
            sql.WHERE(metadata.softDeleteColumn() + " = false");
        }

        return sql.toString();
    }

    /**
     * Generates EXISTS SQL.
     */
    public static String existsById(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");

        SQL sql = new SQL()
            .SELECT("1")
            .FROM(metadata.getFullTableName())
            .WHERE(buildPrimaryKeyCondition(metadata));

        if (metadata.softDelete()) {
            sql.AND().WHERE(metadata.softDeleteColumn() + " = false");
        }

        return sql.toString();
    }

    /**
     * Generates SELECT with pagination.
     */
    public static String selectWithPagination(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");
        int offset = (int) params.get("offset");
        int limit = (int) params.get("limit");
        String orderBy = (String) params.getOrDefault("orderBy", "");

        SQL sql = new SQL()
            .SELECT(metadata.getSelectColumns())
            .FROM(metadata.getFullTableName());

        if (metadata.softDelete()) {
            sql.WHERE(metadata.softDeleteColumn() + " = false");
        }

        if (!orderBy.isEmpty()) {
            sql.ORDER_BY(orderBy);
        }

        return sql.toString() + " LIMIT " + limit + " OFFSET " + offset;
    }

    /**
     * Generates batch INSERT SQL.
     */
    public static String batchInsert(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");
        @SuppressWarnings("unchecked")
        List<Object> entities = (List<Object>) params.get("entities");
        List<ColumnMetadata> insertColumns = metadata.getInsertableColumns();

        String columns = insertColumns.stream()
            .map(ColumnMetadata::columnName)
            .collect(Collectors.joining(", "));

        StringBuilder sql = new StringBuilder();
        sql.append("INSERT INTO ").append(metadata.getFullTableName())
           .append(" (").append(columns).append(") VALUES ");

        for (int i = 0; i < entities.size(); i++) {
            if (i > 0) sql.append(", ");
            sql.append("(");
            sql.append(insertColumns.stream()
                .map(col -> "#{entities[" + i + "]." + col.fieldName() + "}")
                .collect(Collectors.joining(", ")));
            sql.append(")");
        }

        return sql.toString();
    }

    /**
     * Generates SELECT for finding by multiple IDs.
     */
    public static String selectByIds(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");
        @SuppressWarnings("unchecked")
        List<Object> ids = (List<Object>) params.get("ids");
        List<ColumnMetadata> pkColumns = metadata.getPrimaryKeyColumns();

        SQL sql = new SQL()
            .SELECT(metadata.getSelectColumns())
            .FROM(metadata.getFullTableName());

        if (pkColumns.size() == 1) {
            // Simple primary key
            String idList = ids.stream()
                .map(id -> "#{ids[" + ids.indexOf(id) + "]}")
                .collect(Collectors.joining(", "));
            sql.WHERE(pkColumns.get(0).columnName() + " IN (" + idList + ")");
        } else {
            // Composite primary key - use OR conditions
            StringBuilder condition = new StringBuilder("(");
            for (int i = 0; i < ids.size(); i++) {
                if (i > 0) condition.append(" OR ");
                condition.append("(");
                for (int j = 0; j < pkColumns.size(); j++) {
                    if (j > 0) condition.append(" AND ");
                    condition.append(pkColumns.get(j).columnName())
                        .append(" = #{ids[").append(i).append("].").append(pkColumns.get(j).fieldName()).append("}");
                }
                condition.append(")");
            }
            condition.append(")");
            sql.WHERE(condition.toString());
        }

        if (metadata.softDelete()) {
            sql.AND().WHERE(metadata.softDeleteColumn() + " = false");
        }

        return sql.toString();
    }

    // Helper methods

    private static String buildPrimaryKeyCondition(EntityMetadata metadata) {
        return metadata.getPrimaryKeyColumns().stream()
            .map(col -> col.columnName() + " = #{id" +
                (metadata.hasCompositePrimaryKey() ? "." + col.fieldName() : "") + "}")
            .collect(Collectors.joining(" AND "));
    }

    private static String buildPrimaryKeyConditionWithEntity(EntityMetadata metadata) {
        return metadata.getPrimaryKeyColumns().stream()
            .map(col -> col.columnName() + " = #{entity." + col.fieldName() + "}")
            .collect(Collectors.joining(" AND "));
    }
}
