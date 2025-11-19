package com.databricks.crud.query;

import com.databricks.crud.annotation.DatabricksId;
import com.databricks.crud.annotation.DatabricksTable;
import com.databricks.crud.config.DatabricksProperties;
import com.databricks.crud.entity.EntityMetadata;
import com.databricks.crud.entity.EntityMetadataExtractor;
import com.databricks.crud.repository.QueryRepository.Sort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for QueryBuilder.
 */
class QueryBuilderTest {

    private QueryBuilder<TestQueryEntity> builder;
    private EntityMetadata metadata;

    @BeforeEach
    void setUp() {
        DatabricksProperties properties = new DatabricksProperties();
        properties.setDefaultCatalog("catalog");
        properties.setDefaultSchema("schema");
        EntityMetadataExtractor extractor = new EntityMetadataExtractor(properties);
        metadata = extractor.extract(TestQueryEntity.class);
        builder = new QueryBuilder<>(metadata);
    }

    @Test
    void shouldBuildBasicSelect() {
        String sql = builder.build();

        assertTrue(sql.contains("SELECT"));
        assertTrue(sql.contains("FROM catalog.schema.test_query_entity"));
    }

    @Test
    void shouldBuildSelectWithSpecificColumns() {
        String sql = builder.select("id", "name").build();

        assertTrue(sql.contains("SELECT id, name"));
    }

    @Test
    void shouldBuildDistinctSelect() {
        String sql = builder.distinct().build();

        assertTrue(sql.contains("SELECT DISTINCT"));
    }

    @Test
    void shouldBuildWhereClause() {
        String sql = builder.whereEqual("name", "test").build();

        assertTrue(sql.contains("WHERE"));
        assertTrue(sql.contains("name = #{p0}"));
        assertEquals("test", builder.getParameters().get("p0"));
    }

    @Test
    void shouldBuildMultipleWhereConditions() {
        String sql = builder
            .whereEqual("status", "active")
            .whereNotNull("email")
            .build();

        assertTrue(sql.contains("status = #{p0}"));
        assertTrue(sql.contains("email IS NOT NULL"));
        assertTrue(sql.contains("AND"));
    }

    @Test
    void shouldBuildWhereIn() {
        List<String> values = Arrays.asList("a", "b", "c");
        String sql = builder.whereIn("category", values).build();

        assertTrue(sql.contains("category IN ("));
        assertEquals(3, builder.getParameters().size());
    }

    @Test
    void shouldBuildWhereBetween() {
        String sql = builder.whereBetween("price", 10, 100).build();

        assertTrue(sql.contains("BETWEEN"));
        assertTrue(sql.contains("AND"));
    }

    @Test
    void shouldBuildJoin() {
        String sql = builder
            .join("other_table o", "t.id = o.test_id")
            .build();

        assertTrue(sql.contains("INNER JOIN other_table o ON t.id = o.test_id"));
    }

    @Test
    void shouldBuildLeftJoin() {
        String sql = builder
            .leftJoin("other_table o", "t.id = o.test_id")
            .build();

        assertTrue(sql.contains("LEFT JOIN"));
    }

    @Test
    void shouldBuildGroupBy() {
        String sql = builder
            .select("category", "COUNT(*) as count")
            .groupBy("category")
            .build();

        assertTrue(sql.contains("GROUP BY category"));
    }

    @Test
    void shouldBuildHaving() {
        String sql = builder
            .select("category", "COUNT(*) as count")
            .groupBy("category")
            .having("COUNT(*) > 5")
            .build();

        assertTrue(sql.contains("HAVING COUNT(*) > 5"));
    }

    @Test
    void shouldBuildOrderBy() {
        String sql = builder
            .orderBy("name")
            .orderByDesc("created_at")
            .build();

        assertTrue(sql.contains("ORDER BY name, created_at DESC"));
    }

    @Test
    void shouldBuildOrderByWithDirection() {
        String sql = builder
            .orderBy("price", Sort.Direction.DESC)
            .build();

        assertTrue(sql.contains("ORDER BY price DESC"));
    }

    @Test
    void shouldBuildLimitAndOffset() {
        String sql = builder
            .limit(10)
            .offset(20)
            .build();

        assertTrue(sql.contains("LIMIT 10"));
        assertTrue(sql.contains("OFFSET 20"));
    }

    @Test
    void shouldBuildCTE() {
        String sql = builder
            .with("active_users", "SELECT * FROM users WHERE active = true")
            .build();

        assertTrue(sql.startsWith("WITH active_users AS"));
    }

    @Test
    void shouldBuildComplexQuery() {
        String sql = builder
            .select("t.id", "t.name", "SUM(o.amount) as total")
            .leftJoin("orders o", "t.id = o.test_id")
            .whereEqual("t.status", "active")
            .whereNotNull("o.amount")
            .groupBy("t.id", "t.name")
            .having("SUM(o.amount) > 1000")
            .orderByDesc("total")
            .limit(10)
            .build();

        assertTrue(sql.contains("SELECT t.id, t.name, SUM(o.amount) as total"));
        assertTrue(sql.contains("LEFT JOIN orders o"));
        assertTrue(sql.contains("WHERE"));
        assertTrue(sql.contains("GROUP BY"));
        assertTrue(sql.contains("HAVING"));
        assertTrue(sql.contains("ORDER BY"));
        assertTrue(sql.contains("LIMIT"));
    }

    @DatabricksTable
    static class TestQueryEntity {
        @DatabricksId
        private Long id;
        private String name;
        private String category;
        private String status;
        private String email;
        private Double price;
    }
}
