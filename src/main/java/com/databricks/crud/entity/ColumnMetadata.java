package com.databricks.crud.entity;

import java.lang.reflect.Field;

/**
 * Metadata about a single column mapping.
 */
public record ColumnMetadata(
    String fieldName,
    String columnName,
    Field field,
    Class<?> javaType,
    boolean primaryKey,
    int primaryKeyOrder,
    boolean updatable,
    boolean insertable,
    boolean nullable,
    boolean version,
    boolean createdAt,
    boolean updatedAt,
    boolean createdBy,
    boolean updatedBy,
    boolean encrypted,
    boolean sensitive,
    Class<?> typeHandler,
    String columnDefinition,
    int length,
    int precision,
    int scale
) {
    /**
     * Returns whether this column is an audit field.
     */
    public boolean isAuditField() {
        return createdAt || updatedAt || createdBy || updatedBy;
    }

    /**
     * Returns whether this column should be included in SELECT statements.
     */
    public boolean isSelectable() {
        return true; // All columns are selectable
    }

    /**
     * Returns whether this column should be included in UPDATE statements.
     */
    public boolean isUpdatableColumn() {
        return updatable && !primaryKey && !createdAt && !createdBy;
    }

    /**
     * Returns whether this column should be included in INSERT statements.
     */
    public boolean isInsertableColumn() {
        return insertable && !version; // Version starts at default value
    }

    /**
     * Builder for ColumnMetadata.
     */
    public static class Builder {
        private String fieldName;
        private String columnName;
        private Field field;
        private Class<?> javaType;
        private boolean primaryKey;
        private int primaryKeyOrder = 1;
        private boolean updatable = true;
        private boolean insertable = true;
        private boolean nullable = true;
        private boolean version;
        private boolean createdAt;
        private boolean updatedAt;
        private boolean createdBy;
        private boolean updatedBy;
        private boolean encrypted;
        private boolean sensitive;
        private Class<?> typeHandler = void.class;
        private String columnDefinition = "";
        private int length = 255;
        private int precision;
        private int scale;

        public Builder fieldName(String fieldName) {
            this.fieldName = fieldName;
            return this;
        }

        public Builder columnName(String columnName) {
            this.columnName = columnName;
            return this;
        }

        public Builder field(Field field) {
            this.field = field;
            return this;
        }

        public Builder javaType(Class<?> javaType) {
            this.javaType = javaType;
            return this;
        }

        public Builder primaryKey(boolean primaryKey) {
            this.primaryKey = primaryKey;
            return this;
        }

        public Builder primaryKeyOrder(int primaryKeyOrder) {
            this.primaryKeyOrder = primaryKeyOrder;
            return this;
        }

        public Builder updatable(boolean updatable) {
            this.updatable = updatable;
            return this;
        }

        public Builder insertable(boolean insertable) {
            this.insertable = insertable;
            return this;
        }

        public Builder nullable(boolean nullable) {
            this.nullable = nullable;
            return this;
        }

        public Builder version(boolean version) {
            this.version = version;
            return this;
        }

        public Builder createdAt(boolean createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder updatedAt(boolean updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public Builder createdBy(boolean createdBy) {
            this.createdBy = createdBy;
            return this;
        }

        public Builder updatedBy(boolean updatedBy) {
            this.updatedBy = updatedBy;
            return this;
        }

        public Builder encrypted(boolean encrypted) {
            this.encrypted = encrypted;
            return this;
        }

        public Builder sensitive(boolean sensitive) {
            this.sensitive = sensitive;
            return this;
        }

        public Builder typeHandler(Class<?> typeHandler) {
            this.typeHandler = typeHandler;
            return this;
        }

        public Builder columnDefinition(String columnDefinition) {
            this.columnDefinition = columnDefinition;
            return this;
        }

        public Builder length(int length) {
            this.length = length;
            return this;
        }

        public Builder precision(int precision) {
            this.precision = precision;
            return this;
        }

        public Builder scale(int scale) {
            this.scale = scale;
            return this;
        }

        public ColumnMetadata build() {
            return new ColumnMetadata(
                fieldName, columnName, field, javaType, primaryKey, primaryKeyOrder,
                updatable, insertable, nullable, version, createdAt, updatedAt,
                createdBy, updatedBy, encrypted, sensitive, typeHandler,
                columnDefinition, length, precision, scale
            );
        }
    }

    public static Builder builder() {
        return new Builder();
    }
}
