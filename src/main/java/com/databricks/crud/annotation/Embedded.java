package com.databricks.crud.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a field as an embedded object.
 * The embedded object's fields are mapped to columns in the parent table.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Embedded {

    /**
     * Prefix for all embedded columns.
     * If specified, this prefix is added to all column names of the embedded object.
     */
    String prefix() default "";

    /**
     * Whether to override column names defined in the embedded class.
     */
    AttributeOverride[] attributeOverrides() default {};

    /**
     * Defines an attribute override for embedded object fields.
     */
    @interface AttributeOverride {
        /**
         * The name of the field in the embedded object.
         */
        String name();

        /**
         * The column name to use for this field.
         */
        String column();
    }
}
