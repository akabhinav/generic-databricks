package com.databricks.crud.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a field as the last update timestamp.
 * This field is automatically updated when the entity is modified.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface UpdatedAt {

    /**
     * The column name for the updated_at field.
     * If not specified, defaults to "updated_at".
     */
    String name() default "updated_at";
}
