package com.databricks.crud.exception;

/**
 * Exception thrown when there are configuration issues.
 */
public class ConfigurationException extends DatabricksException {

    public ConfigurationException(String message) {
        super("CONFIGURATION_ERROR", message);
    }

    public ConfigurationException(String message, Throwable cause) {
        super("CONFIGURATION_ERROR", message, cause);
    }

    /**
     * Create exception for missing required property.
     */
    public static ConfigurationException missingProperty(String propertyName) {
        return new ConfigurationException("Required property '" + propertyName + "' is not configured");
    }

    /**
     * Create exception for invalid property value.
     */
    public static ConfigurationException invalidProperty(String propertyName, String reason) {
        return new ConfigurationException("Invalid value for property '" + propertyName + "': " + reason);
    }

    /**
     * Create exception for invalid workspace configuration.
     */
    public static ConfigurationException invalidWorkspace(String workspaceName, String reason) {
        return new ConfigurationException("Invalid workspace '" + workspaceName + "': " + reason);
    }
}
