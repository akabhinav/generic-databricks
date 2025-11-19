package com.databricks.crud.repository;

import com.databricks.crud.config.DatabricksProperties;
import com.databricks.crud.delta.MergeBuilder;
import com.databricks.crud.delta.TableHistory;
import com.databricks.crud.entity.EntityMetadataExtractor;
import com.databricks.crud.exception.DeltaLakeException;
import com.databricks.crud.transaction.DatabricksTransactionManager;
import org.mybatis.spring.SqlSessionTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Base implementation of DeltaLakeRepository with Delta Lake specific operations.
 *
 * @param <T>  the entity type
 * @param <ID> the primary key type
 */
public class BaseDeltaLakeRepository<T, ID> extends BaseDatabricksRepository<T, ID>
        implements DeltaLakeRepository<T, ID> {

    private static final Logger log = LoggerFactory.getLogger(BaseDeltaLakeRepository.class);

    public BaseDeltaLakeRepository(Class<T> entityClass,
                                    SqlSessionTemplate sqlSession,
                                    EntityMetadataExtractor metadataExtractor,
                                    DatabricksProperties properties,
                                    DatabricksTransactionManager transactionManager) {
        super(entityClass, sqlSession, metadataExtractor, properties, transactionManager);
    }

    // Time Travel Operations

    @Override
    public Optional<T> findByIdAtVersion(ID id, long version) {
        String sql = String.format(
            "SELECT %s FROM %s VERSION AS OF %d WHERE %s",
            metadata.getSelectColumns(),
            metadata.getFullTableName(),
            version,
            buildIdCondition()
        );

        Map<String, Object> params = new HashMap<>();
        params.put("id", id);

        List<Map<String, Object>> results = sqlSession.selectList("dynamic.custom",
            Map.of("sql", sql, "params", params));

        return results.isEmpty() ? Optional.empty() : Optional.of(mapToEntity(results.get(0)));
    }

    @Override
    public List<T> findAllAtVersion(long version) {
        String sql = String.format(
            "SELECT %s FROM %s VERSION AS OF %d",
            metadata.getSelectColumns(),
            metadata.getFullTableName(),
            version
        );

        if (metadata.softDelete()) {
            sql += " WHERE " + metadata.softDeleteColumn() + " = false";
        }

        List<Map<String, Object>> results = sqlSession.selectList("dynamic.custom",
            Map.of("sql", sql, "params", Map.of()));

        return results.stream()
            .map(this::mapToEntity)
            .collect(Collectors.toList());
    }

    @Override
    public Optional<T> findByIdAtTimestamp(ID id, Instant timestamp) {
        String sql = String.format(
            "SELECT %s FROM %s TIMESTAMP AS OF '%s' WHERE %s",
            metadata.getSelectColumns(),
            metadata.getFullTableName(),
            timestamp.toString(),
            buildIdCondition()
        );

        Map<String, Object> params = new HashMap<>();
        params.put("id", id);

        List<Map<String, Object>> results = sqlSession.selectList("dynamic.custom",
            Map.of("sql", sql, "params", params));

        return results.isEmpty() ? Optional.empty() : Optional.of(mapToEntity(results.get(0)));
    }

    @Override
    public List<T> findAllAtTimestamp(Instant timestamp) {
        String sql = String.format(
            "SELECT %s FROM %s TIMESTAMP AS OF '%s'",
            metadata.getSelectColumns(),
            metadata.getFullTableName(),
            timestamp.toString()
        );

        if (metadata.softDelete()) {
            sql += " WHERE " + metadata.softDeleteColumn() + " = false";
        }

        List<Map<String, Object>> results = sqlSession.selectList("dynamic.custom",
            Map.of("sql", sql, "params", Map.of()));

        return results.stream()
            .map(this::mapToEntity)
            .collect(Collectors.toList());
    }

    @Override
    public long getCurrentVersion() {
        List<TableHistory> history = getHistory(1);
        return history.isEmpty() ? 0 : history.get(0).version();
    }

    @Override
    public List<TableHistory> getHistory() {
        return getHistory(null);
    }

    @Override
    public List<TableHistory> getHistory(int limit) {
        return getHistory(Integer.valueOf(limit));
    }

    private List<TableHistory> getHistory(Integer limit) {
        String sql = "DESCRIBE HISTORY " + metadata.getFullTableName();
        if (limit != null) {
            sql += " LIMIT " + limit;
        }

        List<Map<String, Object>> results = sqlSession.selectList("dynamic.custom",
            Map.of("sql", sql, "params", Map.of()));

        return results.stream()
            .map(TableHistory::fromMap)
            .collect(Collectors.toList());
    }

    // Merge Operations

    @Override
    public MergeBuilder<T> merge() {
        return new MergeBuilder<>(metadata);
    }

    @Override
    public T upsert(T entity, String... matchColumns) {
        setAuditFields(entity, false);

        List<String> columns = matchColumns.length > 0
            ? Arrays.asList(matchColumns)
            : metadata.getPrimaryKeyColumns().stream()
                .map(c -> c.columnName())
                .toList();

        MergeBuilder<T> builder = merge().on(columns.toArray(new String[0]));
        String sql = builder.buildSql(entity);

        Map<String, Object> params = new HashMap<>();
        params.put("source", entity);

        sqlSession.update("dynamic.custom", Map.of("sql", sql, "params", params));

        return entity;
    }

    @Override
    public List<T> upsertAll(List<T> entities, String... matchColumns) {
        List<T> results = new ArrayList<>();
        for (T entity : entities) {
            results.add(upsert(entity, matchColumns));
        }
        return results;
    }

    // Table Maintenance

    @Override
    public OptimizeResult optimize() {
        return optimize(new String[0]);
    }

    @Override
    public OptimizeResult optimize(String... zOrderColumns) {
        StringBuilder sql = new StringBuilder("OPTIMIZE ");
        sql.append(metadata.getFullTableName());

        if (zOrderColumns.length > 0) {
            sql.append(" ZORDER BY (")
               .append(String.join(", ", zOrderColumns))
               .append(")");
        }

        try {
            Map<String, Object> result = sqlSession.selectOne("dynamic.custom",
                Map.of("sql", sql.toString(), "params", Map.of()));

            if (result == null) {
                return new OptimizeResult(0, 0, 0, 0, zOrderColumns.length > 0);
            }

            return new OptimizeResult(
                getLong(result, "num_files_added"),
                getLong(result, "num_files_removed"),
                getLong(result, "size_of_data_compacted"),
                getLong(result, "num_partitions_optimized"),
                zOrderColumns.length > 0
            );
        } catch (Exception e) {
            throw DeltaLakeException.optimizeFailed(metadata.getFullTableName(), e);
        }
    }

    @Override
    public OptimizeResult optimizeWhere(String partitionFilter) {
        String sql = "OPTIMIZE " + metadata.getFullTableName() + " WHERE " + partitionFilter;

        try {
            Map<String, Object> result = sqlSession.selectOne("dynamic.custom",
                Map.of("sql", sql, "params", Map.of()));

            if (result == null) {
                return new OptimizeResult(0, 0, 0, 0, false);
            }

            return new OptimizeResult(
                getLong(result, "num_files_added"),
                getLong(result, "num_files_removed"),
                getLong(result, "size_of_data_compacted"),
                getLong(result, "num_partitions_optimized"),
                false
            );
        } catch (Exception e) {
            throw DeltaLakeException.optimizeFailed(metadata.getFullTableName(), e);
        }
    }

    @Override
    public VacuumResult vacuum() {
        return vacuum(168); // Default 7 days
    }

    @Override
    public VacuumResult vacuum(int retentionHours) {
        String sql = "VACUUM " + metadata.getFullTableName() + " RETAIN " + retentionHours + " HOURS";

        try {
            Map<String, Object> result = sqlSession.selectOne("dynamic.custom",
                Map.of("sql", sql, "params", Map.of()));

            if (result == null) {
                return new VacuumResult(0, 0);
            }

            return new VacuumResult(
                getLong(result, "num_files_deleted"),
                getLong(result, "size_freed")
            );
        } catch (Exception e) {
            throw DeltaLakeException.vacuumFailed(metadata.getFullTableName(), e);
        }
    }

    @Override
    public TableDetails describeDetail() {
        String sql = "DESCRIBE DETAIL " + metadata.getFullTableName();

        Map<String, Object> result = sqlSession.selectOne("dynamic.custom",
            Map.of("sql", sql, "params", Map.of()));

        if (result == null) {
            return null;
        }

        return new TableDetails(
            (String) result.get("format"),
            (String) result.get("id"),
            (String) result.get("name"),
            (String) result.get("description"),
            (String) result.get("location"),
            result.get("createdAt") instanceof java.sql.Timestamp ts ? ts.toInstant() : null,
            result.get("lastModified") instanceof java.sql.Timestamp ts ? ts.toInstant() : null,
            (String) result.get("partitionColumns"),
            getLong(result, "numFiles"),
            getLong(result, "sizeInBytes"),
            result.get("properties"),
            result.containsKey("minReaderVersion") ? getLong(result, "minReaderVersion") : null,
            result.containsKey("minWriterVersion") ? getLong(result, "minWriterVersion") : null
        );
    }

    // Helper methods

    private String buildIdCondition() {
        return metadata.getPrimaryKeyColumns().stream()
            .map(col -> col.columnName() + " = #{id}")
            .collect(Collectors.joining(" AND "));
    }

    private long getLong(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        return 0;
    }
}
