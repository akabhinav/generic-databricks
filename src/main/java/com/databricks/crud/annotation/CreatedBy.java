package com.databricks.crud.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a field as the creator identifier.
 * This field is automatically set when the entity is first persisted.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface CreatedBy {

    /**
     * The column name for the created_by field.
     * If not specified, defaults to "created_by".
     */
    String name() default "created_by";
}
