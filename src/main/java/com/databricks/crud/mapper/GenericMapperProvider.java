package com.databricks.crud.mapper;

import com.databricks.crud.entity.EntityMetadata;
import com.databricks.crud.entity.EntityMetadataExtractor;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Provider for executing dynamic SQL with MyBatis.
 */
@Component
public class GenericMapperProvider {

    private final SqlSessionTemplate sqlSessionTemplate;
    private final EntityMetadataExtractor metadataExtractor;

    public GenericMapperProvider(SqlSessionTemplate sqlSessionTemplate,
                                  EntityMetadataExtractor metadataExtractor) {
        this.sqlSessionTemplate = sqlSessionTemplate;
        this.metadataExtractor = metadataExtractor;
    }

    /**
     * Executes a SELECT query returning a single result.
     */
    public <T> T selectOne(Class<T> entityClass, String statementId, Map<String, Object> params) {
        addMetadata(entityClass, params);
        return sqlSessionTemplate.selectOne(statementId, params);
    }

    /**
     * Executes a SELECT query returning a list.
     */
    public <T> List<T> selectList(Class<T> entityClass, String statementId, Map<String, Object> params) {
        addMetadata(entityClass, params);
        return sqlSessionTemplate.selectList(statementId, params);
    }

    /**
     * Executes an INSERT statement.
     */
    public int insert(Class<?> entityClass, String statementId, Map<String, Object> params) {
        addMetadata(entityClass, params);
        return sqlSessionTemplate.insert(statementId, params);
    }

    /**
     * Executes an UPDATE statement.
     */
    public int update(Class<?> entityClass, String statementId, Map<String, Object> params) {
        addMetadata(entityClass, params);
        return sqlSessionTemplate.update(statementId, params);
    }

    /**
     * Executes a DELETE statement.
     */
    public int delete(Class<?> entityClass, String statementId, Map<String, Object> params) {
        addMetadata(entityClass, params);
        return sqlSessionTemplate.delete(statementId, params);
    }

    /**
     * Creates parameter map with metadata.
     */
    public Map<String, Object> createParams(Class<?> entityClass) {
        Map<String, Object> params = new HashMap<>();
        addMetadata(entityClass, params);
        return params;
    }

    /**
     * Creates parameter map with entity and metadata.
     */
    public Map<String, Object> createParams(Class<?> entityClass, String key, Object value) {
        Map<String, Object> params = new HashMap<>();
        params.put(key, value);
        addMetadata(entityClass, params);
        return params;
    }

    /**
     * Gets entity metadata.
     */
    public EntityMetadata getMetadata(Class<?> entityClass) {
        return metadataExtractor.extract(entityClass);
    }

    /**
     * Adds metadata to params map.
     */
    private void addMetadata(Class<?> entityClass, Map<String, Object> params) {
        params.put("metadata", metadataExtractor.extract(entityClass));
    }
}
