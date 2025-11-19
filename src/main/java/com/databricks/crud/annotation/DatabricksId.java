package com.databricks.crud.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a field as the primary key of the entity.
 * Supports both single and composite primary keys.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DatabricksId {

    /**
     * The column name for this ID field.
     * If not specified, the field name is used with snake_case conversion.
     */
    String name() default "";

    /**
     * The generation strategy for this ID.
     */
    GenerationType strategy() default GenerationType.NONE;

    /**
     * The sequence or generator name for ID generation.
     * Only applicable for certain generation strategies.
     */
    String generator() default "";

    /**
     * Order in composite key (1-based).
     * Used when multiple fields are annotated with @DatabricksId.
     */
    int order() default 1;

    /**
     * ID generation strategies.
     */
    enum GenerationType {
        /**
         * No automatic ID generation. Value must be set manually.
         */
        NONE,

        /**
         * Use UUID for ID generation.
         */
        UUID,

        /**
         * Use auto-increment (identity column).
         */
        AUTO_INCREMENT,

        /**
         * Use a sequence for ID generation.
         */
        SEQUENCE,

        /**
         * Use a custom generator.
         */
        CUSTOM
    }
}
