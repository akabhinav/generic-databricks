package com.databricks.crud.mapper;

import com.databricks.crud.entity.ColumnMetadata;
import com.databricks.crud.entity.EntityMetadata;
import org.apache.ibatis.builder.annotation.ProviderContext;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * SQL provider for Delta Lake specific operations.
 */
public class DeltaSqlProvider {

    /**
     * Generates SELECT with time travel by version.
     */
    public static String selectAtVersion(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");
        long version = (long) params.get("version");

        return String.format(
            "SELECT %s FROM %s VERSION AS OF %d",
            metadata.getSelectColumns(),
            metadata.getFullTableName(),
            version
        );
    }

    /**
     * Generates SELECT with time travel by timestamp.
     */
    public static String selectAtTimestamp(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");
        String timestamp = (String) params.get("timestamp");

        return String.format(
            "SELECT %s FROM %s TIMESTAMP AS OF '%s'",
            metadata.getSelectColumns(),
            metadata.getFullTableName(),
            timestamp
        );
    }

    /**
     * Generates SELECT by ID with time travel by version.
     */
    public static String selectByIdAtVersion(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");
        long version = (long) params.get("version");
        List<ColumnMetadata> pkColumns = metadata.getPrimaryKeyColumns();

        String whereClause = pkColumns.stream()
            .map(col -> col.columnName() + " = #{id}")
            .collect(Collectors.joining(" AND "));

        return String.format(
            "SELECT %s FROM %s VERSION AS OF %d WHERE %s",
            metadata.getSelectColumns(),
            metadata.getFullTableName(),
            version,
            whereClause
        );
    }

    /**
     * Generates MERGE statement for upsert.
     */
    public static String merge(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");
        @SuppressWarnings("unchecked")
        List<String> matchColumns = (List<String>) params.get("matchColumns");

        List<ColumnMetadata> insertColumns = metadata.getInsertableColumns();
        List<ColumnMetadata> updateColumns = metadata.getUpdatableColumns();

        // Build source values
        String sourceColumns = insertColumns.stream()
            .map(col -> "#{entity." + col.fieldName() + "} AS " + col.columnName())
            .collect(Collectors.joining(", "));

        // Build match condition
        String matchCondition = matchColumns.stream()
            .map(col -> "target." + col + " = source." + col)
            .collect(Collectors.joining(" AND "));

        // Build update set clause
        String updateSet = updateColumns.stream()
            .map(col -> "target." + col.columnName() + " = source." + col.columnName())
            .collect(Collectors.joining(", "));

        // Build insert columns and values
        String insertCols = insertColumns.stream()
            .map(ColumnMetadata::columnName)
            .collect(Collectors.joining(", "));

        String insertVals = insertColumns.stream()
            .map(col -> "source." + col.columnName())
            .collect(Collectors.joining(", "));

        return String.format(
            "MERGE INTO %s AS target " +
            "USING (SELECT %s) AS source " +
            "ON %s " +
            "WHEN MATCHED THEN UPDATE SET %s " +
            "WHEN NOT MATCHED THEN INSERT (%s) VALUES (%s)",
            metadata.getFullTableName(),
            sourceColumns,
            matchCondition,
            updateSet,
            insertCols,
            insertVals
        );
    }

    /**
     * Generates batch MERGE statement.
     */
    public static String batchMerge(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");
        @SuppressWarnings("unchecked")
        List<Object> entities = (List<Object>) params.get("entities");
        @SuppressWarnings("unchecked")
        List<String> matchColumns = (List<String>) params.get("matchColumns");

        List<ColumnMetadata> insertColumns = metadata.getInsertableColumns();
        List<ColumnMetadata> updateColumns = metadata.getUpdatableColumns();

        // Build source with all entities
        StringBuilder sourceBuilder = new StringBuilder();
        for (int i = 0; i < entities.size(); i++) {
            if (i > 0) sourceBuilder.append(" UNION ALL ");
            sourceBuilder.append("SELECT ");
            sourceBuilder.append(insertColumns.stream()
                .map(col -> "#{entities[" + i + "]." + col.fieldName() + "} AS " + col.columnName())
                .collect(Collectors.joining(", ")));
        }

        // Build match condition
        String matchCondition = matchColumns.stream()
            .map(col -> "target." + col + " = source." + col)
            .collect(Collectors.joining(" AND "));

        // Build update set clause
        String updateSet = updateColumns.stream()
            .map(col -> "target." + col.columnName() + " = source." + col.columnName())
            .collect(Collectors.joining(", "));

        // Build insert columns and values
        String insertCols = insertColumns.stream()
            .map(ColumnMetadata::columnName)
            .collect(Collectors.joining(", "));

        String insertVals = insertColumns.stream()
            .map(col -> "source." + col.columnName())
            .collect(Collectors.joining(", "));

        return String.format(
            "MERGE INTO %s AS target " +
            "USING (%s) AS source " +
            "ON %s " +
            "WHEN MATCHED THEN UPDATE SET %s " +
            "WHEN NOT MATCHED THEN INSERT (%s) VALUES (%s)",
            metadata.getFullTableName(),
            sourceBuilder.toString(),
            matchCondition,
            updateSet,
            insertCols,
            insertVals
        );
    }

    /**
     * Generates DESCRIBE HISTORY.
     */
    public static String describeHistory(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");
        Integer limit = (Integer) params.get("limit");

        String sql = "DESCRIBE HISTORY " + metadata.getFullTableName();
        if (limit != null) {
            sql += " LIMIT " + limit;
        }
        return sql;
    }

    /**
     * Generates OPTIMIZE command.
     */
    public static String optimize(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");
        @SuppressWarnings("unchecked")
        List<String> zOrderColumns = (List<String>) params.get("zOrderColumns");
        String whereClause = (String) params.get("where");

        StringBuilder sql = new StringBuilder("OPTIMIZE ");
        sql.append(metadata.getFullTableName());

        if (whereClause != null && !whereClause.isEmpty()) {
            sql.append(" WHERE ").append(whereClause);
        }

        if (zOrderColumns != null && !zOrderColumns.isEmpty()) {
            sql.append(" ZORDER BY (")
               .append(String.join(", ", zOrderColumns))
               .append(")");
        }

        return sql.toString();
    }

    /**
     * Generates VACUUM command.
     */
    public static String vacuum(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");
        Integer retentionHours = (Integer) params.get("retentionHours");

        StringBuilder sql = new StringBuilder("VACUUM ");
        sql.append(metadata.getFullTableName());

        if (retentionHours != null) {
            sql.append(" RETAIN ").append(retentionHours).append(" HOURS");
        }

        return sql.toString();
    }

    /**
     * Generates DESCRIBE DETAIL.
     */
    public static String describeDetail(ProviderContext context, Map<String, Object> params) {
        EntityMetadata metadata = (EntityMetadata) params.get("metadata");
        return "DESCRIBE DETAIL " + metadata.getFullTableName();
    }
}
