package com.databricks.crud.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Maps a field to a Databricks table column.
 * Provides column-level configuration for entity fields.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DatabricksColumn {

    /**
     * The column name in the database.
     * If not specified, the field name is used with snake_case conversion.
     */
    String name() default "";

    /**
     * Whether this column can be updated.
     * Set to false for read-only columns.
     */
    boolean updatable() default true;

    /**
     * Whether this column should be included in insert operations.
     */
    boolean insertable() default true;

    /**
     * Whether this column is nullable.
     */
    boolean nullable() default true;

    /**
     * The column's SQL type definition.
     * Used for DDL generation and type handling.
     */
    String columnDefinition() default "";

    /**
     * The length for string columns.
     */
    int length() default 255;

    /**
     * The precision for numeric columns.
     */
    int precision() default 0;

    /**
     * The scale for numeric columns.
     */
    int scale() default 0;

    /**
     * Custom type handler class for this column.
     */
    Class<?> typeHandler() default void.class;

    /**
     * Whether this column should be encrypted.
     */
    boolean encrypted() default false;

    /**
     * Whether this column should be masked in logs.
     */
    boolean sensitive() default false;
}
