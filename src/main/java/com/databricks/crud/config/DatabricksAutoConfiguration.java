package com.databricks.crud.config;

import com.databricks.crud.entity.EntityMetadataExtractor;
import com.databricks.crud.mapper.GenericMapperProvider;
import com.databricks.crud.metrics.DatabricksMetricsCollector;
import com.databricks.crud.repository.DatabricksRepositoryFactory;
import com.databricks.crud.transaction.DatabricksTransactionManager;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.mybatis.spring.mapper.MapperScannerConfigurer;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

/**
 * Auto-configuration for Databricks CRUD Service.
 */
@AutoConfiguration
@EnableConfigurationProperties(DatabricksProperties.class)
@ConditionalOnProperty(prefix = "databricks", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableTransactionManagement
public class DatabricksAutoConfiguration {

    /**
     * Creates the primary DataSource for the default workspace.
     */
    @Bean
    @Primary
    @ConditionalOnMissingBean(DataSource.class)
    public DataSource databricksDataSource(DatabricksProperties properties) {
        String defaultWorkspace = properties.getDefaultWorkspace();
        DatabricksProperties.WorkspaceProperties workspaceProps =
            properties.getWorkspaces().get(defaultWorkspace);

        if (workspaceProps == null) {
            throw new IllegalStateException(
                "No workspace configuration found for: " + defaultWorkspace);
        }

        return createDataSource(defaultWorkspace, workspaceProps, properties.getConnectionPool());
    }

    /**
     * Creates DataSources for all configured workspaces.
     */
    @Bean
    @ConditionalOnMissingBean(name = "databricksDataSources")
    public Map<String, DataSource> databricksDataSources(DatabricksProperties properties) {
        Map<String, DataSource> dataSources = new HashMap<>();

        for (Map.Entry<String, DatabricksProperties.WorkspaceProperties> entry :
                properties.getWorkspaces().entrySet()) {
            DataSource ds = createDataSource(
                entry.getKey(),
                entry.getValue(),
                properties.getConnectionPool()
            );
            dataSources.put(entry.getKey(), ds);
        }

        return dataSources;
    }

    /**
     * Creates the SqlSessionFactory for MyBatis.
     */
    @Bean
    @ConditionalOnMissingBean(SqlSessionFactory.class)
    public SqlSessionFactory sqlSessionFactory(DataSource dataSource,
                                                DatabricksProperties properties) throws Exception {
        SqlSessionFactoryBean factoryBean = new SqlSessionFactoryBean();
        factoryBean.setDataSource(dataSource);

        // Configure MyBatis settings
        org.apache.ibatis.session.Configuration configuration =
            new org.apache.ibatis.session.Configuration();
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setDefaultFetchSize(properties.getQuery().getFetchSize());
        configuration.setDefaultStatementTimeout(
            (int) properties.getQuery().getTimeout().toSeconds());
        configuration.setLazyLoadingEnabled(true);
        configuration.setAggressiveLazyLoading(false);
        configuration.setCacheEnabled(properties.getCache().isEnabled());

        factoryBean.setConfiguration(configuration);

        return factoryBean.getObject();
    }

    /**
     * Creates the SqlSessionTemplate.
     */
    @Bean
    @ConditionalOnMissingBean(SqlSessionTemplate.class)
    public SqlSessionTemplate sqlSessionTemplate(SqlSessionFactory sqlSessionFactory) {
        return new SqlSessionTemplate(sqlSessionFactory);
    }

    /**
     * Creates the transaction manager.
     */
    @Bean
    @Primary
    @ConditionalOnMissingBean(PlatformTransactionManager.class)
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    /**
     * Creates the custom transaction manager wrapper.
     */
    @Bean
    @ConditionalOnMissingBean(DatabricksTransactionManager.class)
    public DatabricksTransactionManager databricksTransactionManager(
            PlatformTransactionManager transactionManager,
            DatabricksProperties properties) {
        return new DatabricksTransactionManager(transactionManager, properties);
    }

    /**
     * Creates the entity metadata extractor.
     */
    @Bean
    @ConditionalOnMissingBean(EntityMetadataExtractor.class)
    public EntityMetadataExtractor entityMetadataExtractor(DatabricksProperties properties) {
        return new EntityMetadataExtractor(properties);
    }

    /**
     * Creates the generic mapper provider.
     */
    @Bean
    @ConditionalOnMissingBean(GenericMapperProvider.class)
    public GenericMapperProvider genericMapperProvider(SqlSessionTemplate sqlSessionTemplate,
                                                        EntityMetadataExtractor metadataExtractor) {
        return new GenericMapperProvider(sqlSessionTemplate, metadataExtractor);
    }

    /**
     * Creates the repository factory.
     */
    @Bean
    @ConditionalOnMissingBean(DatabricksRepositoryFactory.class)
    public DatabricksRepositoryFactory databricksRepositoryFactory(
            SqlSessionTemplate sqlSessionTemplate,
            EntityMetadataExtractor metadataExtractor,
            DatabricksProperties properties,
            DatabricksTransactionManager transactionManager) {
        return new DatabricksRepositoryFactory(
            sqlSessionTemplate,
            metadataExtractor,
            properties,
            transactionManager
        );
    }

    /**
     * Creates the metrics collector.
     */
    @Bean
    @ConditionalOnMissingBean(DatabricksMetricsCollector.class)
    @ConditionalOnProperty(prefix = "databricks.metrics", name = "enabled", havingValue = "true", matchIfMissing = true)
    public DatabricksMetricsCollector metricsCollector(DatabricksProperties properties) {
        return new DatabricksMetricsCollector(properties);
    }

    /**
     * Creates a HikariCP DataSource with the given configuration.
     */
    private DataSource createDataSource(String workspaceName,
                                         DatabricksProperties.WorkspaceProperties workspaceProps,
                                         DatabricksProperties.ConnectionPoolProperties poolProps) {
        HikariConfig config = new HikariConfig();

        // Set pool name
        config.setPoolName("databricks-" + workspaceName);

        // Set JDBC URL
        if (workspaceProps.getJdbcUrl() != null && !workspaceProps.getJdbcUrl().isEmpty()) {
            config.setJdbcUrl(workspaceProps.getJdbcUrl());
        } else {
            config.setJdbcUrl(buildJdbcUrl(workspaceProps));
        }

        // Set driver
        config.setDriverClassName("com.databricks.client.jdbc.Driver");

        // Configure authentication
        configureAuthentication(config, workspaceProps);

        // Configure pool settings
        config.setMaximumPoolSize(poolProps.getMaximumPoolSize());
        config.setMinimumIdle(poolProps.getMinimumIdle());
        config.setConnectionTimeout(poolProps.getConnectionTimeout().toMillis());
        config.setIdleTimeout(poolProps.getIdleTimeout().toMillis());
        config.setMaxLifetime(poolProps.getMaxLifetime().toMillis());
        config.setValidationTimeout(poolProps.getValidationTimeout().toMillis());
        config.setLeakDetectionThreshold(poolProps.getLeakDetectionThreshold().toMillis());

        // Set connection test query
        config.setConnectionTestQuery("SELECT 1");

        return new HikariDataSource(config);
    }

    /**
     * Builds JDBC URL from workspace properties.
     */
    private String buildJdbcUrl(DatabricksProperties.WorkspaceProperties props) {
        StringBuilder url = new StringBuilder("jdbc:databricks://");
        url.append(props.getHost());
        url.append(":443/");

        if (props.getCatalog() != null) {
            url.append(props.getCatalog());
        }

        url.append(";transportMode=http;ssl=");
        url.append(props.isSslEnabled() ? "1" : "0");
        url.append(";httpPath=").append(props.getHttpPath());

        return url.toString();
    }

    /**
     * Configures authentication for the DataSource.
     */
    private void configureAuthentication(HikariConfig config,
                                          DatabricksProperties.WorkspaceProperties props) {
        switch (props.getAuthType()) {
            case TOKEN:
                config.addDataSourceProperty("PWD", props.getToken());
                config.addDataSourceProperty("AuthMech", "3");
                break;
            case OAUTH:
            case SERVICE_PRINCIPAL:
                config.addDataSourceProperty("OAuth2ClientId", props.getClientId());
                config.addDataSourceProperty("OAuth2Secret", props.getClientSecret());
                config.addDataSourceProperty("AuthMech", "11");
                break;
        }
    }
}
