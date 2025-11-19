package com.databricks.crud.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for DatabricksProperties.
 */
class DatabricksPropertiesTest {

    @Test
    void shouldHaveDefaultValues() {
        DatabricksProperties properties = new DatabricksProperties();

        assertTrue(properties.isEnabled());
        assertEquals("main", properties.getDefaultCatalog());
        assertEquals("default", properties.getDefaultSchema());
        assertEquals("default", properties.getDefaultWorkspace());
    }

    @Test
    void shouldHaveDefaultConnectionPoolSettings() {
        DatabricksProperties properties = new DatabricksProperties();
        var poolProps = properties.getConnectionPool();

        assertEquals(10, poolProps.getMaximumPoolSize());
        assertEquals(5, poolProps.getMinimumIdle());
        assertEquals(Duration.ofSeconds(30), poolProps.getConnectionTimeout());
        assertEquals(Duration.ofMinutes(10), poolProps.getIdleTimeout());
    }

    @Test
    void shouldHaveDefaultQuerySettings() {
        DatabricksProperties properties = new DatabricksProperties();
        var queryProps = properties.getQuery();

        assertEquals(Duration.ofMinutes(5), queryProps.getTimeout());
        assertEquals(1000, queryProps.getFetchSize());
        assertEquals(1000, queryProps.getBatchSize());
        assertEquals(10000, queryProps.getMaxRows());
        assertFalse(queryProps.isLogSql());
        assertTrue(queryProps.isLogSlowQueries());
    }

    @Test
    void shouldHaveDefaultRetrySettings() {
        DatabricksProperties properties = new DatabricksProperties();
        var retryProps = properties.getRetry();

        assertTrue(retryProps.isEnabled());
        assertEquals(3, retryProps.getMaxAttempts());
        assertEquals(Duration.ofMillis(500), retryProps.getInitialBackoff());
        assertEquals(2.0, retryProps.getBackoffMultiplier());
    }

    @Test
    void shouldHaveDefaultCacheSettings() {
        DatabricksProperties properties = new DatabricksProperties();
        var cacheProps = properties.getCache();

        assertFalse(cacheProps.isEnabled());
        assertEquals(Duration.ofMinutes(5), cacheProps.getExpiration());
        assertEquals(1000, cacheProps.getMaxSize());
    }

    @Test
    void shouldHaveDefaultMetricsSettings() {
        DatabricksProperties properties = new DatabricksProperties();
        var metricsProps = properties.getMetrics();

        assertTrue(metricsProps.isEnabled());
        assertEquals("databricks.crud", metricsProps.getPrefix());
        assertTrue(metricsProps.isIncludeTags());
    }

    @Test
    void shouldConfigureWorkspace() {
        DatabricksProperties properties = new DatabricksProperties();
        var workspace = new DatabricksProperties.WorkspaceProperties();
        workspace.setHost("example.cloud.databricks.com");
        workspace.setHttpPath("/sql/1.0/warehouses/abc123");
        workspace.setToken("dapi123456");
        workspace.setCatalog("my_catalog");
        workspace.setSchema("my_schema");

        properties.getWorkspaces().put("production", workspace);

        var retrieved = properties.getWorkspaces().get("production");
        assertNotNull(retrieved);
        assertEquals("example.cloud.databricks.com", retrieved.getHost());
        assertEquals("/sql/1.0/warehouses/abc123", retrieved.getHttpPath());
        assertEquals("dapi123456", retrieved.getToken());
    }

    @Test
    void shouldSupportDifferentAuthTypes() {
        var workspace = new DatabricksProperties.WorkspaceProperties();

        workspace.setAuthType(DatabricksProperties.WorkspaceProperties.AuthType.TOKEN);
        assertEquals(DatabricksProperties.WorkspaceProperties.AuthType.TOKEN, workspace.getAuthType());

        workspace.setAuthType(DatabricksProperties.WorkspaceProperties.AuthType.OAUTH);
        assertEquals(DatabricksProperties.WorkspaceProperties.AuthType.OAUTH, workspace.getAuthType());

        workspace.setAuthType(DatabricksProperties.WorkspaceProperties.AuthType.SERVICE_PRINCIPAL);
        assertEquals(DatabricksProperties.WorkspaceProperties.AuthType.SERVICE_PRINCIPAL, workspace.getAuthType());
    }
}
