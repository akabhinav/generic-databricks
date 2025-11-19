package com.databricks.crud.repository;

import com.databricks.crud.config.DatabricksProperties;
import com.databricks.crud.entity.EntityMetadataExtractor;
import com.databricks.crud.transaction.DatabricksTransactionManager;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Factory for creating repository instances.
 */
@Component
public class DatabricksRepositoryFactory {

    private final SqlSessionTemplate sqlSessionTemplate;
    private final EntityMetadataExtractor metadataExtractor;
    private final DatabricksProperties properties;
    private final DatabricksTransactionManager transactionManager;
    private final ConcurrentHashMap<Class<?>, DatabricksRepository<?, ?>> repositoryCache;

    public DatabricksRepositoryFactory(SqlSessionTemplate sqlSessionTemplate,
                                        EntityMetadataExtractor metadataExtractor,
                                        DatabricksProperties properties,
                                        DatabricksTransactionManager transactionManager) {
        this.sqlSessionTemplate = sqlSessionTemplate;
        this.metadataExtractor = metadataExtractor;
        this.properties = properties;
        this.transactionManager = transactionManager;
        this.repositoryCache = new ConcurrentHashMap<>();
    }

    /**
     * Gets or creates a repository for the given entity class.
     *
     * @param entityClass the entity class
     * @param <T>         the entity type
     * @param <ID>        the ID type
     * @return the repository instance
     */
    @SuppressWarnings("unchecked")
    public <T, ID> DatabricksRepository<T, ID> getRepository(Class<T> entityClass) {
        return (DatabricksRepository<T, ID>) repositoryCache.computeIfAbsent(
            entityClass,
            this::createRepository
        );
    }

    /**
     * Gets or creates a Delta Lake repository for the given entity class.
     *
     * @param entityClass the entity class
     * @param <T>         the entity type
     * @param <ID>        the ID type
     * @return the Delta Lake repository instance
     */
    @SuppressWarnings("unchecked")
    public <T, ID> DeltaLakeRepository<T, ID> getDeltaLakeRepository(Class<T> entityClass) {
        return (DeltaLakeRepository<T, ID>) repositoryCache.computeIfAbsent(
            entityClass,
            this::createDeltaLakeRepository
        );
    }

    /**
     * Creates a new repository instance.
     */
    private <T> DatabricksRepository<T, ?> createRepository(Class<T> entityClass) {
        return new BaseDatabricksRepository<>(
            entityClass,
            sqlSessionTemplate,
            metadataExtractor,
            properties,
            transactionManager
        );
    }

    /**
     * Creates a new Delta Lake repository instance.
     */
    private <T> DeltaLakeRepository<T, ?> createDeltaLakeRepository(Class<T> entityClass) {
        return new BaseDeltaLakeRepository<>(
            entityClass,
            sqlSessionTemplate,
            metadataExtractor,
            properties,
            transactionManager
        );
    }

    /**
     * Clears the repository cache.
     */
    public void clearCache() {
        repositoryCache.clear();
    }
}
