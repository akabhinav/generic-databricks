package com.databricks.crud.entity;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Metadata about an entity class and its database mapping.
 */
public record EntityMetadata(
    Class<?> entityClass,
    String tableName,
    String catalog,
    String schema,
    boolean softDelete,
    String softDeleteColumn,
    boolean versioningEnabled,
    String versionColumn,
    boolean auditEnabled,
    List<ColumnMetadata> columns,
    Map<String, ColumnMetadata> columnsByFieldName,
    Map<String, ColumnMetadata> columnsByColumnName
) {

    /**
     * Returns the fully qualified table name.
     */
    public String getFullTableName() {
        StringBuilder sb = new StringBuilder();
        if (catalog != null && !catalog.isEmpty()) {
            sb.append(catalog).append(".");
        }
        if (schema != null && !schema.isEmpty()) {
            sb.append(schema).append(".");
        }
        sb.append(tableName);
        return sb.toString();
    }

    /**
     * Returns the primary key columns.
     */
    public List<ColumnMetadata> getPrimaryKeyColumns() {
        return columns.stream()
            .filter(ColumnMetadata::primaryKey)
            .sorted((a, b) -> Integer.compare(a.primaryKeyOrder(), b.primaryKeyOrder()))
            .toList();
    }

    /**
     * Returns true if the entity has a composite primary key.
     */
    public boolean hasCompositePrimaryKey() {
        return getPrimaryKeyColumns().size() > 1;
    }

    /**
     * Returns the version column if present.
     */
    public Optional<ColumnMetadata> getVersionColumn() {
        return columns.stream()
            .filter(ColumnMetadata::version)
            .findFirst();
    }

    /**
     * Returns columns that should be included in INSERT statements.
     */
    public List<ColumnMetadata> getInsertableColumns() {
        return columns.stream()
            .filter(ColumnMetadata::isInsertableColumn)
            .toList();
    }

    /**
     * Returns columns that should be included in UPDATE statements.
     */
    public List<ColumnMetadata> getUpdatableColumns() {
        return columns.stream()
            .filter(ColumnMetadata::isUpdatableColumn)
            .toList();
    }

    /**
     * Returns all selectable column names as a comma-separated string.
     */
    public String getSelectColumns() {
        return columns.stream()
            .filter(ColumnMetadata::isSelectable)
            .map(ColumnMetadata::columnName)
            .collect(Collectors.joining(", "));
    }

    /**
     * Returns column metadata by field name.
     */
    public Optional<ColumnMetadata> getColumnByFieldName(String fieldName) {
        return Optional.ofNullable(columnsByFieldName.get(fieldName));
    }

    /**
     * Returns column metadata by column name.
     */
    public Optional<ColumnMetadata> getColumnByColumnName(String columnName) {
        return Optional.ofNullable(columnsByColumnName.get(columnName));
    }

    /**
     * Returns the audit columns.
     */
    public List<ColumnMetadata> getAuditColumns() {
        return columns.stream()
            .filter(ColumnMetadata::isAuditField)
            .toList();
    }

    /**
     * Builder for EntityMetadata.
     */
    public static class Builder {
        private Class<?> entityClass;
        private String tableName;
        private String catalog;
        private String schema;
        private boolean softDelete;
        private String softDeleteColumn = "is_deleted";
        private boolean versioningEnabled;
        private String versionColumn = "version";
        private boolean auditEnabled;
        private List<ColumnMetadata> columns;

        public Builder entityClass(Class<?> entityClass) {
            this.entityClass = entityClass;
            return this;
        }

        public Builder tableName(String tableName) {
            this.tableName = tableName;
            return this;
        }

        public Builder catalog(String catalog) {
            this.catalog = catalog;
            return this;
        }

        public Builder schema(String schema) {
            this.schema = schema;
            return this;
        }

        public Builder softDelete(boolean softDelete) {
            this.softDelete = softDelete;
            return this;
        }

        public Builder softDeleteColumn(String softDeleteColumn) {
            this.softDeleteColumn = softDeleteColumn;
            return this;
        }

        public Builder versioningEnabled(boolean versioningEnabled) {
            this.versioningEnabled = versioningEnabled;
            return this;
        }

        public Builder versionColumn(String versionColumn) {
            this.versionColumn = versionColumn;
            return this;
        }

        public Builder auditEnabled(boolean auditEnabled) {
            this.auditEnabled = auditEnabled;
            return this;
        }

        public Builder columns(List<ColumnMetadata> columns) {
            this.columns = columns;
            return this;
        }

        public EntityMetadata build() {
            Map<String, ColumnMetadata> byFieldName = columns.stream()
                .collect(Collectors.toMap(ColumnMetadata::fieldName, c -> c));
            Map<String, ColumnMetadata> byColumnName = columns.stream()
                .collect(Collectors.toMap(ColumnMetadata::columnName, c -> c));

            return new EntityMetadata(
                entityClass, tableName, catalog, schema, softDelete, softDeleteColumn,
                versioningEnabled, versionColumn, auditEnabled, columns,
                byFieldName, byColumnName
            );
        }
    }

    public static Builder builder() {
        return new Builder();
    }
}
