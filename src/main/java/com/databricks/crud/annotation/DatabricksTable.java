package com.databricks.crud.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a class as a Databricks table entity.
 * This annotation is used to map a Java class to a Databricks Delta table.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DatabricksTable {

    /**
     * The name of the table. If not specified, the class name is used.
     */
    String name() default "";

    /**
     * The catalog name where the table resides.
     * If not specified, uses the default catalog from configuration.
     */
    String catalog() default "";

    /**
     * The schema (database) name where the table resides.
     * If not specified, uses the default schema from configuration.
     */
    String schema() default "";

    /**
     * Whether this table supports soft delete.
     * If true, delete operations will set a deleted flag instead of removing rows.
     */
    boolean softDelete() default false;

    /**
     * The column name used for soft delete flag.
     * Only applicable when softDelete is true.
     */
    String softDeleteColumn() default "is_deleted";

    /**
     * Whether to enable optimistic locking for this table.
     */
    boolean enableVersioning() default false;

    /**
     * The column name used for version control in optimistic locking.
     * Only applicable when enableVersioning is true.
     */
    String versionColumn() default "version";

    /**
     * Whether to enable audit fields (created_at, updated_at, created_by, updated_by).
     */
    boolean enableAudit() default false;
}
