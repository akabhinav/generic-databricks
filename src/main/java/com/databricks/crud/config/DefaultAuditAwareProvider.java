package com.databricks.crud.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Default implementation of AuditAwareProvider.
 * Returns "system" as the default user.
 */
@Component
@ConditionalOnMissingBean(AuditAwareProvider.class)
public class DefaultAuditAwareProvider implements AuditAwareProvider {

    @Override
    public Optional<String> getCurrentUser() {
        return Optional.of("system");
    }
}
