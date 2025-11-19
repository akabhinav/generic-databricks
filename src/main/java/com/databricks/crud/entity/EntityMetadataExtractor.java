package com.databricks.crud.entity;

import com.databricks.crud.annotation.*;
import com.databricks.crud.config.DatabricksProperties;
import com.databricks.crud.exception.MappingException;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Utility for extracting entity metadata from annotated classes.
 */
@Component
public class EntityMetadataExtractor {

    private final DatabricksProperties properties;
    private final ConcurrentHashMap<Class<?>, EntityMetadata> metadataCache;

    public EntityMetadataExtractor(DatabricksProperties properties) {
        this.properties = properties;
        this.metadataCache = new ConcurrentHashMap<>();
    }

    /**
     * Extracts metadata from an entity class.
     *
     * @param entityClass the entity class
     * @return the extracted metadata
     */
    public EntityMetadata extract(Class<?> entityClass) {
        return metadataCache.computeIfAbsent(entityClass, this::doExtract);
    }

    private EntityMetadata doExtract(Class<?> entityClass) {
        DatabricksTable tableAnnotation = entityClass.getAnnotation(DatabricksTable.class);
        if (tableAnnotation == null) {
            throw MappingException.missingTableAnnotation(entityClass);
        }

        // Extract table-level metadata
        String tableName = tableAnnotation.name().isEmpty()
            ? toSnakeCase(entityClass.getSimpleName())
            : tableAnnotation.name();

        String catalog = tableAnnotation.catalog().isEmpty()
            ? properties.getDefaultCatalog()
            : tableAnnotation.catalog();

        String schema = tableAnnotation.schema().isEmpty()
            ? properties.getDefaultSchema()
            : tableAnnotation.schema();

        // Extract column metadata
        List<ColumnMetadata> columns = extractColumns(entityClass);

        // Validate primary key exists
        boolean hasPrimaryKey = columns.stream().anyMatch(ColumnMetadata::primaryKey);
        if (!hasPrimaryKey) {
            throw MappingException.missingPrimaryKey(entityClass);
        }

        return EntityMetadata.builder()
            .entityClass(entityClass)
            .tableName(tableName)
            .catalog(catalog)
            .schema(schema)
            .softDelete(tableAnnotation.softDelete())
            .softDeleteColumn(tableAnnotation.softDeleteColumn())
            .versioningEnabled(tableAnnotation.enableVersioning())
            .versionColumn(tableAnnotation.versionColumn())
            .auditEnabled(tableAnnotation.enableAudit())
            .columns(columns)
            .build();
    }

    private List<ColumnMetadata> extractColumns(Class<?> entityClass) {
        List<ColumnMetadata> columns = new ArrayList<>();
        Set<String> processedFields = new HashSet<>();

        // Process class hierarchy
        Class<?> currentClass = entityClass;
        while (currentClass != null && currentClass != Object.class) {
            for (Field field : currentClass.getDeclaredFields()) {
                // Skip static, transient fields, and already processed
                if (Modifier.isStatic(field.getModifiers()) ||
                    Modifier.isTransient(field.getModifiers()) ||
                    field.isAnnotationPresent(Transient.class) ||
                    processedFields.contains(field.getName())) {
                    continue;
                }

                // Handle embedded fields
                if (field.isAnnotationPresent(Embedded.class)) {
                    columns.addAll(extractEmbeddedColumns(field));
                    processedFields.add(field.getName());
                    continue;
                }

                ColumnMetadata column = extractColumnMetadata(field);
                columns.add(column);
                processedFields.add(field.getName());
            }
            currentClass = currentClass.getSuperclass();
        }

        return columns;
    }

    private ColumnMetadata extractColumnMetadata(Field field) {
        field.setAccessible(true);

        ColumnMetadata.Builder builder = ColumnMetadata.builder()
            .fieldName(field.getName())
            .field(field)
            .javaType(field.getType());

        // Check for @DatabricksId
        DatabricksId idAnnotation = field.getAnnotation(DatabricksId.class);
        if (idAnnotation != null) {
            builder.primaryKey(true)
                .primaryKeyOrder(idAnnotation.order())
                .updatable(false);

            String columnName = idAnnotation.name().isEmpty()
                ? toSnakeCase(field.getName())
                : idAnnotation.name();
            builder.columnName(columnName);
        }

        // Check for @DatabricksColumn
        DatabricksColumn columnAnnotation = field.getAnnotation(DatabricksColumn.class);
        if (columnAnnotation != null) {
            String columnName = columnAnnotation.name().isEmpty()
                ? toSnakeCase(field.getName())
                : columnAnnotation.name();
            builder.columnName(columnName)
                .updatable(columnAnnotation.updatable())
                .insertable(columnAnnotation.insertable())
                .nullable(columnAnnotation.nullable())
                .columnDefinition(columnAnnotation.columnDefinition())
                .length(columnAnnotation.length())
                .precision(columnAnnotation.precision())
                .scale(columnAnnotation.scale())
                .typeHandler(columnAnnotation.typeHandler())
                .encrypted(columnAnnotation.encrypted())
                .sensitive(columnAnnotation.sensitive());
        } else if (idAnnotation == null) {
            // Default column name
            builder.columnName(toSnakeCase(field.getName()));
        }

        // Check for @Version
        if (field.isAnnotationPresent(Version.class)) {
            Version versionAnnotation = field.getAnnotation(Version.class);
            builder.version(true)
                .updatable(false);
            if (!versionAnnotation.name().isEmpty()) {
                builder.columnName(versionAnnotation.name());
            }
        }

        // Check for audit annotations
        if (field.isAnnotationPresent(CreatedAt.class)) {
            CreatedAt annotation = field.getAnnotation(CreatedAt.class);
            builder.createdAt(true)
                .updatable(false)
                .columnName(annotation.name());
        }

        if (field.isAnnotationPresent(UpdatedAt.class)) {
            UpdatedAt annotation = field.getAnnotation(UpdatedAt.class);
            builder.updatedAt(true)
                .columnName(annotation.name());
        }

        if (field.isAnnotationPresent(CreatedBy.class)) {
            CreatedBy annotation = field.getAnnotation(CreatedBy.class);
            builder.createdBy(true)
                .updatable(false)
                .columnName(annotation.name());
        }

        if (field.isAnnotationPresent(UpdatedBy.class)) {
            UpdatedBy annotation = field.getAnnotation(UpdatedBy.class);
            builder.updatedBy(true)
                .columnName(annotation.name());
        }

        return builder.build();
    }

    private List<ColumnMetadata> extractEmbeddedColumns(Field embeddedField) {
        Embedded embeddedAnnotation = embeddedField.getAnnotation(Embedded.class);
        String prefix = embeddedAnnotation.prefix();
        Map<String, String> overrides = new HashMap<>();

        for (Embedded.AttributeOverride override : embeddedAnnotation.attributeOverrides()) {
            overrides.put(override.name(), override.column());
        }

        List<ColumnMetadata> columns = new ArrayList<>();
        Class<?> embeddedType = embeddedField.getType();

        for (Field field : embeddedType.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) ||
                Modifier.isTransient(field.getModifiers()) ||
                field.isAnnotationPresent(Transient.class)) {
                continue;
            }

            ColumnMetadata baseColumn = extractColumnMetadata(field);

            // Apply prefix and overrides
            String columnName = overrides.getOrDefault(
                field.getName(),
                prefix + baseColumn.columnName()
            );

            // Create new column metadata with embedded field name
            ColumnMetadata embeddedColumn = ColumnMetadata.builder()
                .fieldName(embeddedField.getName() + "." + field.getName())
                .columnName(columnName)
                .field(field)
                .javaType(baseColumn.javaType())
                .primaryKey(baseColumn.primaryKey())
                .primaryKeyOrder(baseColumn.primaryKeyOrder())
                .updatable(baseColumn.updatable())
                .insertable(baseColumn.insertable())
                .nullable(baseColumn.nullable())
                .version(baseColumn.version())
                .typeHandler(baseColumn.typeHandler())
                .columnDefinition(baseColumn.columnDefinition())
                .length(baseColumn.length())
                .precision(baseColumn.precision())
                .scale(baseColumn.scale())
                .build();

            columns.add(embeddedColumn);
        }

        return columns;
    }

    /**
     * Converts a camelCase string to snake_case.
     */
    public static String toSnakeCase(String camelCase) {
        if (camelCase == null || camelCase.isEmpty()) {
            return camelCase;
        }

        StringBuilder result = new StringBuilder();
        for (int i = 0; i < camelCase.length(); i++) {
            char c = camelCase.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i > 0) {
                    result.append('_');
                }
                result.append(Character.toLowerCase(c));
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    /**
     * Clears the metadata cache.
     */
    public void clearCache() {
        metadataCache.clear();
    }

    /**
     * Gets cached metadata or null if not cached.
     */
    public EntityMetadata getCached(Class<?> entityClass) {
        return metadataCache.get(entityClass);
    }
}
