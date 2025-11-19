package com.databricks.crud.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a field as the version field for optimistic locking.
 * The version is automatically incremented on each update.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Version {

    /**
     * The column name for the version field.
     * If not specified, the field name is used with snake_case conversion.
     */
    String name() default "";
}
