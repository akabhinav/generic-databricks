package com.databricks.crud.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Configuration properties for Databricks CRUD Service.
 */
@ConfigurationProperties(prefix = "databricks")
public class DatabricksProperties {

    /**
     * Whether to enable Databricks CRUD auto-configuration.
     */
    private boolean enabled = true;

    /**
     * The default catalog to use when not specified in entity annotations.
     */
    private String defaultCatalog = "main";

    /**
     * The default schema to use when not specified in entity annotations.
     */
    private String defaultSchema = "default";

    /**
     * Default workspace name for single-workspace setups.
     */
    private String defaultWorkspace = "default";

    /**
     * Configuration for multiple Databricks workspaces.
     */
    private Map<String, WorkspaceProperties> workspaces = new HashMap<>();

    /**
     * Connection pool configuration.
     */
    @NestedConfigurationProperty
    private ConnectionPoolProperties connectionPool = new ConnectionPoolProperties();

    /**
     * Query execution configuration.
     */
    @NestedConfigurationProperty
    private QueryProperties query = new QueryProperties();

    /**
     * Retry configuration.
     */
    @NestedConfigurationProperty
    private RetryProperties retry = new RetryProperties();

    /**
     * Cache configuration.
     */
    @NestedConfigurationProperty
    private CacheProperties cache = new CacheProperties();

    /**
     * Metrics configuration.
     */
    @NestedConfigurationProperty
    private MetricsProperties metrics = new MetricsProperties();

    // Getters and setters

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getDefaultCatalog() {
        return defaultCatalog;
    }

    public void setDefaultCatalog(String defaultCatalog) {
        this.defaultCatalog = defaultCatalog;
    }

    public String getDefaultSchema() {
        return defaultSchema;
    }

    public void setDefaultSchema(String defaultSchema) {
        this.defaultSchema = defaultSchema;
    }

    public String getDefaultWorkspace() {
        return defaultWorkspace;
    }

    public void setDefaultWorkspace(String defaultWorkspace) {
        this.defaultWorkspace = defaultWorkspace;
    }

    public Map<String, WorkspaceProperties> getWorkspaces() {
        return workspaces;
    }

    public void setWorkspaces(Map<String, WorkspaceProperties> workspaces) {
        this.workspaces = workspaces;
    }

    public ConnectionPoolProperties getConnectionPool() {
        return connectionPool;
    }

    public void setConnectionPool(ConnectionPoolProperties connectionPool) {
        this.connectionPool = connectionPool;
    }

    public QueryProperties getQuery() {
        return query;
    }

    public void setQuery(QueryProperties query) {
        this.query = query;
    }

    public RetryProperties getRetry() {
        return retry;
    }

    public void setRetry(RetryProperties retry) {
        this.retry = retry;
    }

    public CacheProperties getCache() {
        return cache;
    }

    public void setCache(CacheProperties cache) {
        this.cache = cache;
    }

    public MetricsProperties getMetrics() {
        return metrics;
    }

    public void setMetrics(MetricsProperties metrics) {
        this.metrics = metrics;
    }

    /**
     * Properties for a Databricks workspace.
     */
    public static class WorkspaceProperties {

        /**
         * JDBC URL for the Databricks workspace.
         */
        private String jdbcUrl;

        /**
         * Databricks host URL.
         */
        private String host;

        /**
         * HTTP path for the SQL warehouse or cluster.
         */
        private String httpPath;

        /**
         * Personal access token for authentication.
         */
        private String token;

        /**
         * OAuth 2.0 client ID for service principal authentication.
         */
        private String clientId;

        /**
         * OAuth 2.0 client secret for service principal authentication.
         */
        private String clientSecret;

        /**
         * Authentication type (TOKEN, OAUTH, SERVICE_PRINCIPAL).
         */
        private AuthType authType = AuthType.TOKEN;

        /**
         * Default catalog for this workspace.
         */
        private String catalog;

        /**
         * Default schema for this workspace.
         */
        private String schema;

        /**
         * SSL/TLS enabled.
         */
        private boolean sslEnabled = true;

        /**
         * Trust store path for SSL.
         */
        private String trustStorePath;

        /**
         * Trust store password.
         */
        private String trustStorePassword;

        // Getters and setters

        public String getJdbcUrl() {
            return jdbcUrl;
        }

        public void setJdbcUrl(String jdbcUrl) {
            this.jdbcUrl = jdbcUrl;
        }

        public String getHost() {
            return host;
        }

        public void setHost(String host) {
            this.host = host;
        }

        public String getHttpPath() {
            return httpPath;
        }

        public void setHttpPath(String httpPath) {
            this.httpPath = httpPath;
        }

        public String getToken() {
            return token;
        }

        public void setToken(String token) {
            this.token = token;
        }

        public String getClientId() {
            return clientId;
        }

        public void setClientId(String clientId) {
            this.clientId = clientId;
        }

        public String getClientSecret() {
            return clientSecret;
        }

        public void setClientSecret(String clientSecret) {
            this.clientSecret = clientSecret;
        }

        public AuthType getAuthType() {
            return authType;
        }

        public void setAuthType(AuthType authType) {
            this.authType = authType;
        }

        public String getCatalog() {
            return catalog;
        }

        public void setCatalog(String catalog) {
            this.catalog = catalog;
        }

        public String getSchema() {
            return schema;
        }

        public void setSchema(String schema) {
            this.schema = schema;
        }

        public boolean isSslEnabled() {
            return sslEnabled;
        }

        public void setSslEnabled(boolean sslEnabled) {
            this.sslEnabled = sslEnabled;
        }

        public String getTrustStorePath() {
            return trustStorePath;
        }

        public void setTrustStorePath(String trustStorePath) {
            this.trustStorePath = trustStorePath;
        }

        public String getTrustStorePassword() {
            return trustStorePassword;
        }

        public void setTrustStorePassword(String trustStorePassword) {
            this.trustStorePassword = trustStorePassword;
        }

        public enum AuthType {
            TOKEN,
            OAUTH,
            SERVICE_PRINCIPAL
        }
    }

    /**
     * Connection pool properties.
     */
    public static class ConnectionPoolProperties {

        /**
         * Maximum number of connections in the pool.
         */
        private int maximumPoolSize = 10;

        /**
         * Minimum number of idle connections.
         */
        private int minimumIdle = 5;

        /**
         * Connection timeout.
         */
        private Duration connectionTimeout = Duration.ofSeconds(30);

        /**
         * Idle timeout before connection is removed.
         */
        private Duration idleTimeout = Duration.ofMinutes(10);

        /**
         * Maximum lifetime of a connection.
         */
        private Duration maxLifetime = Duration.ofMinutes(30);

        /**
         * Validation timeout for connection testing.
         */
        private Duration validationTimeout = Duration.ofSeconds(5);

        /**
         * Leak detection threshold.
         */
        private Duration leakDetectionThreshold = Duration.ofMinutes(2);

        // Getters and setters

        public int getMaximumPoolSize() {
            return maximumPoolSize;
        }

        public void setMaximumPoolSize(int maximumPoolSize) {
            this.maximumPoolSize = maximumPoolSize;
        }

        public int getMinimumIdle() {
            return minimumIdle;
        }

        public void setMinimumIdle(int minimumIdle) {
            this.minimumIdle = minimumIdle;
        }

        public Duration getConnectionTimeout() {
            return connectionTimeout;
        }

        public void setConnectionTimeout(Duration connectionTimeout) {
            this.connectionTimeout = connectionTimeout;
        }

        public Duration getIdleTimeout() {
            return idleTimeout;
        }

        public void setIdleTimeout(Duration idleTimeout) {
            this.idleTimeout = idleTimeout;
        }

        public Duration getMaxLifetime() {
            return maxLifetime;
        }

        public void setMaxLifetime(Duration maxLifetime) {
            this.maxLifetime = maxLifetime;
        }

        public Duration getValidationTimeout() {
            return validationTimeout;
        }

        public void setValidationTimeout(Duration validationTimeout) {
            this.validationTimeout = validationTimeout;
        }

        public Duration getLeakDetectionThreshold() {
            return leakDetectionThreshold;
        }

        public void setLeakDetectionThreshold(Duration leakDetectionThreshold) {
            this.leakDetectionThreshold = leakDetectionThreshold;
        }
    }

    /**
     * Query execution properties.
     */
    public static class QueryProperties {

        /**
         * Default query timeout.
         */
        private Duration timeout = Duration.ofMinutes(5);

        /**
         * Default fetch size for result sets.
         */
        private int fetchSize = 1000;

        /**
         * Default batch size for batch operations.
         */
        private int batchSize = 1000;

        /**
         * Maximum number of rows to return.
         */
        private int maxRows = 10000;

        /**
         * Whether to log SQL statements.
         */
        private boolean logSql = false;

        /**
         * Whether to log slow queries.
         */
        private boolean logSlowQueries = true;

        /**
         * Threshold for slow query logging.
         */
        private Duration slowQueryThreshold = Duration.ofSeconds(5);

        // Getters and setters

        public Duration getTimeout() {
            return timeout;
        }

        public void setTimeout(Duration timeout) {
            this.timeout = timeout;
        }

        public int getFetchSize() {
            return fetchSize;
        }

        public void setFetchSize(int fetchSize) {
            this.fetchSize = fetchSize;
        }

        public int getBatchSize() {
            return batchSize;
        }

        public void setBatchSize(int batchSize) {
            this.batchSize = batchSize;
        }

        public int getMaxRows() {
            return maxRows;
        }

        public void setMaxRows(int maxRows) {
            this.maxRows = maxRows;
        }

        public boolean isLogSql() {
            return logSql;
        }

        public void setLogSql(boolean logSql) {
            this.logSql = logSql;
        }

        public boolean isLogSlowQueries() {
            return logSlowQueries;
        }

        public void setLogSlowQueries(boolean logSlowQueries) {
            this.logSlowQueries = logSlowQueries;
        }

        public Duration getSlowQueryThreshold() {
            return slowQueryThreshold;
        }

        public void setSlowQueryThreshold(Duration slowQueryThreshold) {
            this.slowQueryThreshold = slowQueryThreshold;
        }
    }

    /**
     * Retry properties.
     */
    public static class RetryProperties {

        /**
         * Whether to enable retry.
         */
        private boolean enabled = true;

        /**
         * Maximum number of retry attempts.
         */
        private int maxAttempts = 3;

        /**
         * Initial backoff duration.
         */
        private Duration initialBackoff = Duration.ofMillis(500);

        /**
         * Maximum backoff duration.
         */
        private Duration maxBackoff = Duration.ofSeconds(5);

        /**
         * Backoff multiplier.
         */
        private double backoffMultiplier = 2.0;

        // Getters and setters

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getMaxAttempts() {
            return maxAttempts;
        }

        public void setMaxAttempts(int maxAttempts) {
            this.maxAttempts = maxAttempts;
        }

        public Duration getInitialBackoff() {
            return initialBackoff;
        }

        public void setInitialBackoff(Duration initialBackoff) {
            this.initialBackoff = initialBackoff;
        }

        public Duration getMaxBackoff() {
            return maxBackoff;
        }

        public void setMaxBackoff(Duration maxBackoff) {
            this.maxBackoff = maxBackoff;
        }

        public double getBackoffMultiplier() {
            return backoffMultiplier;
        }

        public void setBackoffMultiplier(double backoffMultiplier) {
            this.backoffMultiplier = backoffMultiplier;
        }
    }

    /**
     * Cache properties.
     */
    public static class CacheProperties {

        /**
         * Whether to enable caching.
         */
        private boolean enabled = false;

        /**
         * Cache expiration time.
         */
        private Duration expiration = Duration.ofMinutes(5);

        /**
         * Maximum cache size.
         */
        private int maxSize = 1000;

        /**
         * Whether to cache metadata.
         */
        private boolean cacheMetadata = true;

        // Getters and setters

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public Duration getExpiration() {
            return expiration;
        }

        public void setExpiration(Duration expiration) {
            this.expiration = expiration;
        }

        public int getMaxSize() {
            return maxSize;
        }

        public void setMaxSize(int maxSize) {
            this.maxSize = maxSize;
        }

        public boolean isCacheMetadata() {
            return cacheMetadata;
        }

        public void setCacheMetadata(boolean cacheMetadata) {
            this.cacheMetadata = cacheMetadata;
        }
    }

    /**
     * Metrics properties.
     */
    public static class MetricsProperties {

        /**
         * Whether to enable metrics collection.
         */
        private boolean enabled = true;

        /**
         * Metrics prefix.
         */
        private String prefix = "databricks.crud";

        /**
         * Whether to include tags.
         */
        private boolean includeTags = true;

        // Getters and setters

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getPrefix() {
            return prefix;
        }

        public void setPrefix(String prefix) {
            this.prefix = prefix;
        }

        public boolean isIncludeTags() {
            return includeTags;
        }

        public void setIncludeTags(boolean includeTags) {
            this.includeTags = includeTags;
        }
    }
}
