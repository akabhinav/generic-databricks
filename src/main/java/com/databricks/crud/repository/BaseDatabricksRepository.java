package com.databricks.crud.repository;

import com.databricks.crud.config.DatabricksProperties;
import com.databricks.crud.entity.ColumnMetadata;
import com.databricks.crud.entity.EntityMetadata;
import com.databricks.crud.entity.EntityMetadataExtractor;
import com.databricks.crud.exception.EntityNotFoundException;
import com.databricks.crud.exception.OptimisticLockException;
import com.databricks.crud.exception.QueryException;
import com.databricks.crud.query.CriteriaBuilder;
import com.databricks.crud.query.QueryBuilder;
import com.databricks.crud.query.Specification;
import com.databricks.crud.transaction.DatabricksTransactionManager;
import org.mybatis.spring.SqlSessionTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Base implementation of DatabricksRepository.
 *
 * @param <T>  the entity type
 * @param <ID> the primary key type
 */
@SuppressWarnings("unchecked")
public class BaseDatabricksRepository<T, ID> implements DatabricksRepository<T, ID> {

    private static final Logger log = LoggerFactory.getLogger(BaseDatabricksRepository.class);

    protected final Class<T> entityClass;
    protected final SqlSessionTemplate sqlSession;
    protected final EntityMetadataExtractor metadataExtractor;
    protected final DatabricksProperties properties;
    protected final DatabricksTransactionManager transactionManager;
    protected final EntityMetadata metadata;

    public BaseDatabricksRepository(Class<T> entityClass,
                                     SqlSessionTemplate sqlSession,
                                     EntityMetadataExtractor metadataExtractor,
                                     DatabricksProperties properties,
                                     DatabricksTransactionManager transactionManager) {
        this.entityClass = entityClass;
        this.sqlSession = sqlSession;
        this.metadataExtractor = metadataExtractor;
        this.properties = properties;
        this.transactionManager = transactionManager;
        this.metadata = metadataExtractor.extract(entityClass);
    }

    // CrudRepository implementation

    @Override
    public T save(T entity) {
        setAuditFields(entity, true);
        String sql = buildInsertSql();
        Map<String, Object> params = createParams(entity);

        int rows = sqlSession.insert("dynamic.insert", params);
        if (rows == 0) {
            throw new QueryException("Failed to insert entity");
        }

        log.debug("Inserted entity of type {} ", entityClass.getSimpleName());
        return entity;
    }

    @Override
    public T update(T entity) {
        setAuditFields(entity, false);
        String sql = buildUpdateSql();
        Map<String, Object> params = createParams(entity);

        int rows = sqlSession.update("dynamic.update", params);
        if (rows == 0) {
            if (metadata.versioningEnabled()) {
                throw new OptimisticLockException(entityClass, getIdValue(entity));
            }
            throw new EntityNotFoundException(entityClass, getIdValue(entity));
        }

        // Increment version in entity
        incrementVersion(entity);

        log.debug("Updated entity of type {}", entityClass.getSimpleName());
        return entity;
    }

    @Override
    public T saveOrUpdate(T entity) {
        ID id = getIdValue(entity);
        if (id == null || !existsById(id)) {
            return save(entity);
        }
        return update(entity);
    }

    @Override
    public Optional<T> findById(ID id) {
        String sql = buildSelectByIdSql();
        Map<String, Object> params = new HashMap<>();
        params.put("id", id);
        params.put("metadata", metadata);

        List<Map<String, Object>> results = sqlSession.selectList("dynamic.selectById", params);
        if (results.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(mapToEntity(results.get(0)));
    }

    @Override
    public T getById(ID id) {
        return findById(id)
            .orElseThrow(() -> new EntityNotFoundException(entityClass, id));
    }

    @Override
    public boolean existsById(ID id) {
        String sql = buildExistsSql();
        Map<String, Object> params = new HashMap<>();
        params.put("id", id);
        params.put("metadata", metadata);

        Integer result = sqlSession.selectOne("dynamic.exists", params);
        return result != null;
    }

    @Override
    public List<T> findAll() {
        String sql = buildSelectAllSql();
        Map<String, Object> params = new HashMap<>();
        params.put("metadata", metadata);

        List<Map<String, Object>> results = sqlSession.selectList("dynamic.selectAll", params);
        return results.stream()
            .map(this::mapToEntity)
            .collect(Collectors.toList());
    }

    @Override
    public List<T> findAllById(Iterable<ID> ids) {
        List<ID> idList = StreamSupport.stream(ids.spliterator(), false)
            .collect(Collectors.toList());

        if (idList.isEmpty()) {
            return Collections.emptyList();
        }

        Map<String, Object> params = new HashMap<>();
        params.put("ids", idList);
        params.put("metadata", metadata);

        List<Map<String, Object>> results = sqlSession.selectList("dynamic.selectByIds", params);
        return results.stream()
            .map(this::mapToEntity)
            .collect(Collectors.toList());
    }

    @Override
    public long count() {
        Map<String, Object> params = new HashMap<>();
        params.put("metadata", metadata);

        Long result = sqlSession.selectOne("dynamic.count", params);
        return result != null ? result : 0;
    }

    @Override
    public boolean deleteById(ID id) {
        Map<String, Object> params = new HashMap<>();
        params.put("id", id);
        params.put("metadata", metadata);

        int rows = sqlSession.delete("dynamic.deleteById", params);
        return rows > 0;
    }

    @Override
    public boolean delete(T entity) {
        return deleteById(getIdValue(entity));
    }

    @Override
    public long deleteAll() {
        Map<String, Object> params = new HashMap<>();
        params.put("metadata", metadata);

        return sqlSession.delete("dynamic.deleteAll", params);
    }

    // BatchRepository implementation

    @Override
    public List<T> saveAll(Iterable<T> entities) {
        return saveAll(entities, properties.getQuery().getBatchSize());
    }

    @Override
    public List<T> saveAll(Iterable<T> entities, int batchSize) {
        List<T> entityList = StreamSupport.stream(entities.spliterator(), false)
            .collect(Collectors.toList());

        List<T> result = new ArrayList<>();
        for (int i = 0; i < entityList.size(); i += batchSize) {
            int end = Math.min(i + batchSize, entityList.size());
            List<T> batch = entityList.subList(i, end);
            batch.forEach(e -> setAuditFields(e, true));

            Map<String, Object> params = new HashMap<>();
            params.put("entities", batch);
            params.put("metadata", metadata);

            sqlSession.insert("dynamic.batchInsert", params);
            result.addAll(batch);
        }

        return result;
    }

    @Override
    public List<T> updateAll(Iterable<T> entities) {
        return updateAll(entities, properties.getQuery().getBatchSize());
    }

    @Override
    public List<T> updateAll(Iterable<T> entities, int batchSize) {
        List<T> result = new ArrayList<>();
        for (T entity : entities) {
            result.add(update(entity));
        }
        return result;
    }

    @Override
    public List<T> saveOrUpdateAll(Iterable<T> entities) {
        List<T> result = new ArrayList<>();
        for (T entity : entities) {
            result.add(saveOrUpdate(entity));
        }
        return result;
    }

    @Override
    public long deleteAllById(Iterable<ID> ids) {
        long count = 0;
        for (ID id : ids) {
            if (deleteById(id)) {
                count++;
            }
        }
        return count;
    }

    @Override
    public long deleteAll(Iterable<T> entities) {
        long count = 0;
        for (T entity : entities) {
            if (delete(entity)) {
                count++;
            }
        }
        return count;
    }

    @Override
    public int batchInsert(List<T> entities) {
        return batchInsert(entities, properties.getQuery().getBatchSize());
    }

    @Override
    public int batchInsert(List<T> entities, int batchSize) {
        if (entities.isEmpty()) return 0;

        int totalInserted = 0;
        for (int i = 0; i < entities.size(); i += batchSize) {
            int end = Math.min(i + batchSize, entities.size());
            List<T> batch = entities.subList(i, end);
            batch.forEach(e -> setAuditFields(e, true));

            Map<String, Object> params = new HashMap<>();
            params.put("entities", batch);
            params.put("metadata", metadata);

            totalInserted += sqlSession.insert("dynamic.batchInsert", params);
        }

        return totalInserted;
    }

    @Override
    public int batchUpdate(List<T> entities) {
        int count = 0;
        for (T entity : entities) {
            update(entity);
            count++;
        }
        return count;
    }

    @Override
    public int batchDelete(List<ID> ids) {
        int count = 0;
        for (ID id : ids) {
            if (deleteById(id)) {
                count++;
            }
        }
        return count;
    }

    // QueryRepository implementation

    @Override
    public List<T> findAll(Specification<T> spec) {
        CriteriaBuilder builder = new CriteriaBuilder(metadata);
        String predicate = spec.toPredicate(builder);

        String sql = "SELECT " + metadata.getSelectColumns() +
                    " FROM " + metadata.getFullTableName() +
                    " WHERE " + predicate;

        Map<String, Object> params = new HashMap<>(builder.getParameters());
        params.putAll(spec.getParameters());

        List<Map<String, Object>> results = sqlSession.selectList("dynamic.custom",
            Map.of("sql", sql, "params", params));

        return results.stream()
            .map(this::mapToEntity)
            .collect(Collectors.toList());
    }

    @Override
    public Optional<T> findOne(Specification<T> spec) {
        List<T> results = findAll(spec);
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    @Override
    public long count(Specification<T> spec) {
        CriteriaBuilder builder = new CriteriaBuilder(metadata);
        String predicate = spec.toPredicate(builder);

        String sql = "SELECT COUNT(*) FROM " + metadata.getFullTableName() +
                    " WHERE " + predicate;

        Map<String, Object> params = new HashMap<>(builder.getParameters());
        params.putAll(spec.getParameters());

        Long result = sqlSession.selectOne("dynamic.custom",
            Map.of("sql", sql, "params", params));
        return result != null ? result : 0;
    }

    @Override
    public boolean exists(Specification<T> spec) {
        return count(spec) > 0;
    }

    @Override
    public long delete(Specification<T> spec) {
        CriteriaBuilder builder = new CriteriaBuilder(metadata);
        String predicate = spec.toPredicate(builder);

        String sql;
        if (metadata.softDelete()) {
            sql = "UPDATE " + metadata.getFullTableName() +
                  " SET " + metadata.softDeleteColumn() + " = true" +
                  " WHERE " + predicate;
        } else {
            sql = "DELETE FROM " + metadata.getFullTableName() +
                  " WHERE " + predicate;
        }

        Map<String, Object> params = new HashMap<>(builder.getParameters());
        params.putAll(spec.getParameters());

        return sqlSession.delete("dynamic.custom", Map.of("sql", sql, "params", params));
    }

    @Override
    public Page<T> findAll(int page, int size) {
        return findAll(page, size, null);
    }

    @Override
    public Page<T> findAll(int page, int size, Sort sort) {
        long total = count();

        int offset = page * size;
        String orderBy = sort != null ? buildOrderBy(sort) : "";

        Map<String, Object> params = new HashMap<>();
        params.put("metadata", metadata);
        params.put("offset", offset);
        params.put("limit", size);
        params.put("orderBy", orderBy);

        List<Map<String, Object>> results = sqlSession.selectList("dynamic.selectWithPagination", params);
        List<T> content = results.stream()
            .map(this::mapToEntity)
            .collect(Collectors.toList());

        return Page.of(content, page, size, total);
    }

    @Override
    public Page<T> findAll(Specification<T> spec, int page, int size) {
        return findAll(spec, page, size, null);
    }

    @Override
    public Page<T> findAll(Specification<T> spec, int page, int size, Sort sort) {
        long total = count(spec);

        CriteriaBuilder builder = new CriteriaBuilder(metadata);
        String predicate = spec.toPredicate(builder);

        String sql = "SELECT " + metadata.getSelectColumns() +
                    " FROM " + metadata.getFullTableName() +
                    " WHERE " + predicate;

        if (sort != null) {
            sql += " ORDER BY " + buildOrderBy(sort);
        }

        sql += " LIMIT " + size + " OFFSET " + (page * size);

        Map<String, Object> params = new HashMap<>(builder.getParameters());
        params.putAll(spec.getParameters());

        List<Map<String, Object>> results = sqlSession.selectList("dynamic.custom",
            Map.of("sql", sql, "params", params));

        List<T> content = results.stream()
            .map(this::mapToEntity)
            .collect(Collectors.toList());

        return Page.of(content, page, size, total);
    }

    @Override
    public QueryBuilder<T> query() {
        return new QueryBuilder<>(metadata);
    }

    @Override
    public List<T> findByQuery(String sql, Object... params) {
        Map<String, Object> paramMap = new HashMap<>();
        paramMap.put("sql", sql);
        for (int i = 0; i < params.length; i++) {
            paramMap.put("param" + i, params[i]);
        }

        List<Map<String, Object>> results = sqlSession.selectList("dynamic.custom", paramMap);
        return results.stream()
            .map(this::mapToEntity)
            .collect(Collectors.toList());
    }

    @Override
    public Optional<T> findOneByQuery(String sql, Object... params) {
        List<T> results = findByQuery(sql, params);
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    @Override
    public int executeUpdate(String sql, Object... params) {
        Map<String, Object> paramMap = new HashMap<>();
        paramMap.put("sql", sql);
        for (int i = 0; i < params.length; i++) {
            paramMap.put("param" + i, params[i]);
        }

        return sqlSession.update("dynamic.custom", paramMap);
    }

    // DatabricksRepository specific methods

    @Override
    public Class<T> getEntityClass() {
        return entityClass;
    }

    @Override
    public Class<ID> getIdClass() {
        return (Class<ID>) metadata.getPrimaryKeyColumns().get(0).javaType();
    }

    @Override
    public String getTableName() {
        return metadata.getFullTableName();
    }

    @Override
    public T refresh(T entity) {
        ID id = getIdValue(entity);
        return getById(id);
    }

    @Override
    public void detach(T entity) {
        // No-op for stateless implementation
    }

    @Override
    public void clear() {
        // No-op for stateless implementation
    }

    @Override
    public void flush() {
        // No-op for stateless implementation
    }

    // Helper methods

    protected Map<String, Object> createParams(T entity) {
        Map<String, Object> params = new HashMap<>();
        params.put("entity", entity);
        params.put("metadata", metadata);
        return params;
    }

    protected ID getIdValue(T entity) {
        try {
            List<ColumnMetadata> pkColumns = metadata.getPrimaryKeyColumns();
            if (pkColumns.size() == 1) {
                Field field = pkColumns.get(0).field();
                field.setAccessible(true);
                return (ID) field.get(entity);
            }
            // For composite keys, return the entity itself as ID
            return (ID) entity;
        } catch (IllegalAccessException e) {
            throw new RuntimeException("Failed to get ID value", e);
        }
    }

    protected T mapToEntity(Map<String, Object> row) {
        try {
            T entity = entityClass.getDeclaredConstructor().newInstance();

            for (ColumnMetadata column : metadata.columns()) {
                Object value = row.get(column.columnName());
                if (value != null) {
                    Field field = column.field();
                    field.setAccessible(true);
                    field.set(entity, convertValue(value, field.getType()));
                }
            }

            return entity;
        } catch (Exception e) {
            throw new RuntimeException("Failed to map result to entity", e);
        }
    }

    protected Object convertValue(Object value, Class<?> targetType) {
        if (value == null) return null;
        if (targetType.isInstance(value)) return value;

        // Handle common conversions
        if (targetType == String.class) return value.toString();
        if (targetType == Long.class || targetType == long.class) {
            return ((Number) value).longValue();
        }
        if (targetType == Integer.class || targetType == int.class) {
            return ((Number) value).intValue();
        }
        if (targetType == Double.class || targetType == double.class) {
            return ((Number) value).doubleValue();
        }
        if (targetType == Boolean.class || targetType == boolean.class) {
            return value;
        }
        if (targetType == Instant.class && value instanceof java.sql.Timestamp) {
            return ((java.sql.Timestamp) value).toInstant();
        }

        return value;
    }

    protected void setAuditFields(T entity, boolean isNew) {
        if (!metadata.auditEnabled()) return;

        try {
            Instant now = Instant.now();
            String user = "system"; // Should be injected from AuditAwareProvider

            for (ColumnMetadata column : metadata.columns()) {
                Field field = column.field();
                field.setAccessible(true);

                if (isNew && column.createdAt()) {
                    field.set(entity, now);
                }
                if (isNew && column.createdBy()) {
                    field.set(entity, user);
                }
                if (column.updatedAt()) {
                    field.set(entity, now);
                }
                if (column.updatedBy()) {
                    field.set(entity, user);
                }
            }
        } catch (IllegalAccessException e) {
            log.warn("Failed to set audit fields", e);
        }
    }

    protected void incrementVersion(T entity) {
        if (!metadata.versioningEnabled()) return;

        metadata.getVersionColumn().ifPresent(column -> {
            try {
                Field field = column.field();
                field.setAccessible(true);
                Object value = field.get(entity);
                if (value instanceof Long) {
                    field.set(entity, (Long) value + 1);
                } else if (value instanceof Integer) {
                    field.set(entity, (Integer) value + 1);
                }
            } catch (IllegalAccessException e) {
                log.warn("Failed to increment version", e);
            }
        });
    }

    protected String buildOrderBy(Sort sort) {
        return sort.orders().stream()
            .map(order -> {
                String column = metadata.getColumnByFieldName(order.property())
                    .map(ColumnMetadata::columnName)
                    .orElse(order.property());
                return column + " " + order.direction().name();
            })
            .collect(Collectors.joining(", "));
    }

    // SQL builders (simplified versions)

    private String buildInsertSql() {
        return "INSERT"; // Actual SQL is built by SqlProvider
    }

    private String buildUpdateSql() {
        return "UPDATE"; // Actual SQL is built by SqlProvider
    }

    private String buildSelectByIdSql() {
        return "SELECT"; // Actual SQL is built by SqlProvider
    }

    private String buildSelectAllSql() {
        return "SELECT"; // Actual SQL is built by SqlProvider
    }

    private String buildExistsSql() {
        return "EXISTS"; // Actual SQL is built by SqlProvider
    }
}
