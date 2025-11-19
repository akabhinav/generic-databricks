package com.databricks.crud.config;

import java.util.Optional;

/**
 * Interface for providing the current user for audit fields.
 * Implementations should return the current user's identifier.
 */
public interface AuditAwareProvider {

    /**
     * Returns the identifier of the current user.
     *
     * @return the current user's identifier, or empty if not available
     */
    Optional<String> getCurrentUser();
}
