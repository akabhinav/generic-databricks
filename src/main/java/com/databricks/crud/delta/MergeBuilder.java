package com.databricks.crud.delta;

import com.databricks.crud.entity.ColumnMetadata;
import com.databricks.crud.entity.EntityMetadata;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Builder for Delta Lake MERGE operations.
 *
 * @param <T> the entity type
 */
public class MergeBuilder<T> {

    private final EntityMetadata metadata;
    private final List<String> matchColumns = new ArrayList<>();
    private final List<String> updateColumns = new ArrayList<>();
    private final List<String> insertColumns = new ArrayList<>();
    private String whenMatchedCondition;
    private String whenNotMatchedCondition;
    private boolean updateAll = true;
    private boolean insertAll = true;
    private boolean deleteWhenMatched = false;

    public MergeBuilder(EntityMetadata metadata) {
        this.metadata = metadata;
    }

    /**
     * Sets the columns to match on.
     */
    public MergeBuilder<T> on(String... columns) {
        matchColumns.addAll(Arrays.asList(columns));
        return this;
    }

    /**
     * Sets columns to update when matched.
     */
    public MergeBuilder<T> updateColumns(String... columns) {
        updateColumns.addAll(Arrays.asList(columns));
        updateAll = false;
        return this;
    }

    /**
     * Sets columns to insert when not matched.
     */
    public MergeBuilder<T> insertColumns(String... columns) {
        insertColumns.addAll(Arrays.asList(columns));
        insertAll = false;
        return this;
    }

    /**
     * Adds a condition for WHEN MATCHED clause.
     */
    public MergeBuilder<T> whenMatched(String condition) {
        this.whenMatchedCondition = condition;
        return this;
    }

    /**
     * Adds a condition for WHEN NOT MATCHED clause.
     */
    public MergeBuilder<T> whenNotMatched(String condition) {
        this.whenNotMatchedCondition = condition;
        return this;
    }

    /**
     * Deletes matched rows instead of updating.
     */
    public MergeBuilder<T> deleteWhenMatched() {
        this.deleteWhenMatched = true;
        return this;
    }

    /**
     * Builds the MERGE SQL statement.
     */
    public String buildSql(T sourceEntity) {
        if (matchColumns.isEmpty()) {
            // Default to primary key columns
            matchColumns.addAll(metadata.getPrimaryKeyColumns().stream()
                .map(ColumnMetadata::columnName)
                .toList());
        }

        List<ColumnMetadata> allInsertCols = insertAll
            ? metadata.getInsertableColumns()
            : metadata.columns().stream()
                .filter(c -> insertColumns.contains(c.columnName()) || insertColumns.contains(c.fieldName()))
                .toList();

        List<ColumnMetadata> allUpdateCols = updateAll
            ? metadata.getUpdatableColumns()
            : metadata.columns().stream()
                .filter(c -> updateColumns.contains(c.columnName()) || updateColumns.contains(c.fieldName()))
                .toList();

        // Build source values
        String sourceValues = allInsertCols.stream()
            .map(col -> "#{source." + col.fieldName() + "} AS " + col.columnName())
            .collect(Collectors.joining(", "));

        // Build match condition
        String matchCondition = matchColumns.stream()
            .map(col -> "target." + col + " = source." + col)
            .collect(Collectors.joining(" AND "));

        StringBuilder sql = new StringBuilder();
        sql.append("MERGE INTO ").append(metadata.getFullTableName()).append(" AS target\n");
        sql.append("USING (SELECT ").append(sourceValues).append(") AS source\n");
        sql.append("ON ").append(matchCondition).append("\n");

        // WHEN MATCHED
        if (deleteWhenMatched) {
            sql.append("WHEN MATCHED ");
            if (whenMatchedCondition != null) {
                sql.append("AND ").append(whenMatchedCondition).append(" ");
            }
            sql.append("THEN DELETE\n");
        } else {
            sql.append("WHEN MATCHED ");
            if (whenMatchedCondition != null) {
                sql.append("AND ").append(whenMatchedCondition).append(" ");
            }
            sql.append("THEN UPDATE SET ");
            sql.append(allUpdateCols.stream()
                .map(col -> "target." + col.columnName() + " = source." + col.columnName())
                .collect(Collectors.joining(", ")));
            sql.append("\n");
        }

        // WHEN NOT MATCHED
        sql.append("WHEN NOT MATCHED ");
        if (whenNotMatchedCondition != null) {
            sql.append("AND ").append(whenNotMatchedCondition).append(" ");
        }
        sql.append("THEN INSERT (");
        sql.append(allInsertCols.stream()
            .map(ColumnMetadata::columnName)
            .collect(Collectors.joining(", ")));
        sql.append(") VALUES (");
        sql.append(allInsertCols.stream()
            .map(col -> "source." + col.columnName())
            .collect(Collectors.joining(", ")));
        sql.append(")");

        return sql.toString();
    }

    /**
     * Gets the match columns.
     */
    public List<String> getMatchColumns() {
        return Collections.unmodifiableList(matchColumns);
    }
}
