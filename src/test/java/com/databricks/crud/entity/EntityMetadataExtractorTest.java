package com.databricks.crud.entity;

import com.databricks.crud.annotation.*;
import com.databricks.crud.config.DatabricksProperties;
import com.databricks.crud.exception.MappingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for EntityMetadataExtractor.
 */
class EntityMetadataExtractorTest {

    private EntityMetadataExtractor extractor;

    @BeforeEach
    void setUp() {
        DatabricksProperties properties = new DatabricksProperties();
        properties.setDefaultCatalog("test_catalog");
        properties.setDefaultSchema("test_schema");
        extractor = new EntityMetadataExtractor(properties);
    }

    @Test
    void shouldExtractBasicTableMetadata() {
        EntityMetadata metadata = extractor.extract(TestEntity.class);

        assertEquals("test_entity", metadata.tableName());
        assertEquals("test_catalog", metadata.catalog());
        assertEquals("test_schema", metadata.schema());
        assertEquals("test_catalog.test_schema.test_entity", metadata.getFullTableName());
    }

    @Test
    void shouldExtractCustomTableName() {
        EntityMetadata metadata = extractor.extract(CustomTableEntity.class);

        assertEquals("custom_table", metadata.tableName());
        assertEquals("custom_catalog", metadata.catalog());
        assertEquals("custom_schema", metadata.schema());
    }

    @Test
    void shouldExtractPrimaryKey() {
        EntityMetadata metadata = extractor.extract(TestEntity.class);

        var pkColumns = metadata.getPrimaryKeyColumns();
        assertEquals(1, pkColumns.size());
        assertEquals("id", pkColumns.get(0).columnName());
        assertTrue(pkColumns.get(0).primaryKey());
    }

    @Test
    void shouldExtractColumnMetadata() {
        EntityMetadata metadata = extractor.extract(TestEntity.class);

        var nameColumn = metadata.getColumnByFieldName("name").orElseThrow();
        assertEquals("name", nameColumn.columnName());
        assertTrue(nameColumn.updatable());
        assertTrue(nameColumn.insertable());
    }

    @Test
    void shouldExtractCustomColumnName() {
        EntityMetadata metadata = extractor.extract(TestEntity.class);

        var column = metadata.getColumnByFieldName("customColumn").orElseThrow();
        assertEquals("custom_col", column.columnName());
    }

    @Test
    void shouldExtractVersionColumn() {
        EntityMetadata metadata = extractor.extract(VersionedEntity.class);

        assertTrue(metadata.versioningEnabled());
        var versionCol = metadata.getVersionColumn().orElseThrow();
        assertTrue(versionCol.version());
    }

    @Test
    void shouldExtractAuditColumns() {
        EntityMetadata metadata = extractor.extract(AuditedEntity.class);

        assertTrue(metadata.auditEnabled());
        var auditCols = metadata.getAuditColumns();
        assertEquals(4, auditCols.size());
    }

    @Test
    void shouldHandleSoftDelete() {
        EntityMetadata metadata = extractor.extract(SoftDeleteEntity.class);

        assertTrue(metadata.softDelete());
        assertEquals("deleted", metadata.softDeleteColumn());
    }

    @Test
    void shouldThrowOnMissingTableAnnotation() {
        assertThrows(MappingException.class, () -> extractor.extract(NoAnnotationEntity.class));
    }

    @Test
    void shouldThrowOnMissingPrimaryKey() {
        assertThrows(MappingException.class, () -> extractor.extract(NoPrimaryKeyEntity.class));
    }

    @Test
    void shouldConvertCamelCaseToSnakeCase() {
        assertEquals("test_entity", EntityMetadataExtractor.toSnakeCase("TestEntity"));
        assertEquals("my_column_name", EntityMetadataExtractor.toSnakeCase("myColumnName"));
        assertEquals("id", EntityMetadataExtractor.toSnakeCase("id"));
        assertEquals("http_url", EntityMetadataExtractor.toSnakeCase("httpUrl"));
    }

    @Test
    void shouldIgnoreTransientFields() {
        EntityMetadata metadata = extractor.extract(TestEntity.class);

        assertFalse(metadata.getColumnByFieldName("transientField").isPresent());
    }

    @Test
    void shouldExtractCompositePrimaryKey() {
        EntityMetadata metadata = extractor.extract(CompositeKeyEntity.class);

        var pkColumns = metadata.getPrimaryKeyColumns();
        assertEquals(2, pkColumns.size());
        assertTrue(metadata.hasCompositePrimaryKey());
    }

    // Test entities

    @DatabricksTable
    static class TestEntity {
        @DatabricksId
        private Long id;

        private String name;

        @DatabricksColumn(name = "custom_col")
        private String customColumn;

        @Transient
        private String transientField;
    }

    @DatabricksTable(name = "custom_table", catalog = "custom_catalog", schema = "custom_schema")
    static class CustomTableEntity {
        @DatabricksId
        private Long id;
    }

    @DatabricksTable(enableVersioning = true)
    static class VersionedEntity {
        @DatabricksId
        private Long id;

        @Version
        private Long version;
    }

    @DatabricksTable(enableAudit = true)
    static class AuditedEntity {
        @DatabricksId
        private Long id;

        @CreatedAt
        private Instant createdAt;

        @UpdatedAt
        private Instant updatedAt;

        @CreatedBy
        private String createdBy;

        @UpdatedBy
        private String updatedBy;
    }

    @DatabricksTable(softDelete = true, softDeleteColumn = "deleted")
    static class SoftDeleteEntity {
        @DatabricksId
        private Long id;

        private boolean deleted;
    }

    @DatabricksTable
    static class CompositeKeyEntity {
        @DatabricksId(order = 1)
        private Long tenantId;

        @DatabricksId(order = 2)
        private Long entityId;
    }

    static class NoAnnotationEntity {
        private Long id;
    }

    @DatabricksTable
    static class NoPrimaryKeyEntity {
        private String name;
    }
}
