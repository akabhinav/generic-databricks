package com.databricks.crud.transaction;

import com.databricks.crud.config.DatabricksProperties;
import com.databricks.crud.exception.TransactionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;

import java.util.function.Supplier;

/**
 * Transaction manager wrapper for Databricks operations.
 * Provides both declarative and programmatic transaction support.
 */
public class DatabricksTransactionManager {

    private static final Logger log = LoggerFactory.getLogger(DatabricksTransactionManager.class);

    private final PlatformTransactionManager transactionManager;
    private final DatabricksProperties properties;

    public DatabricksTransactionManager(PlatformTransactionManager transactionManager,
                                         DatabricksProperties properties) {
        this.transactionManager = transactionManager;
        this.properties = properties;
    }

    /**
     * Executes code within a transaction.
     *
     * @param action the action to execute
     * @param <T>    the return type
     * @return the result of the action
     */
    public <T> T executeInTransaction(Supplier<T> action) {
        return executeInTransaction(action, TransactionDefinition.ISOLATION_DEFAULT);
    }

    /**
     * Executes code within a transaction with specified isolation level.
     *
     * @param action         the action to execute
     * @param isolationLevel the isolation level
     * @param <T>            the return type
     * @return the result of the action
     */
    public <T> T executeInTransaction(Supplier<T> action, int isolationLevel) {
        DefaultTransactionDefinition def = new DefaultTransactionDefinition();
        def.setIsolationLevel(isolationLevel);
        def.setTimeout((int) properties.getQuery().getTimeout().toSeconds());

        TransactionStatus status = transactionManager.getTransaction(def);

        try {
            T result = action.get();
            transactionManager.commit(status);
            return result;
        } catch (Exception e) {
            try {
                transactionManager.rollback(status);
            } catch (Exception rollbackEx) {
                log.error("Failed to rollback transaction", rollbackEx);
                throw TransactionException.rollbackFailed(rollbackEx);
            }
            throw e;
        }
    }

    /**
     * Executes code within a transaction without return value.
     *
     * @param action the action to execute
     */
    public void executeInTransaction(Runnable action) {
        executeInTransaction(() -> {
            action.run();
            return null;
        });
    }

    /**
     * Executes code within a read-only transaction.
     *
     * @param action the action to execute
     * @param <T>    the return type
     * @return the result of the action
     */
    public <T> T executeInReadOnlyTransaction(Supplier<T> action) {
        DefaultTransactionDefinition def = new DefaultTransactionDefinition();
        def.setReadOnly(true);
        def.setTimeout((int) properties.getQuery().getTimeout().toSeconds());

        TransactionStatus status = transactionManager.getTransaction(def);

        try {
            T result = action.get();
            transactionManager.commit(status);
            return result;
        } catch (Exception e) {
            transactionManager.rollback(status);
            throw e;
        }
    }

    /**
     * Executes code in a new transaction (PROPAGATION_REQUIRES_NEW).
     *
     * @param action the action to execute
     * @param <T>    the return type
     * @return the result of the action
     */
    public <T> T executeInNewTransaction(Supplier<T> action) {
        DefaultTransactionDefinition def = new DefaultTransactionDefinition();
        def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        def.setTimeout((int) properties.getQuery().getTimeout().toSeconds());

        TransactionStatus status = transactionManager.getTransaction(def);

        try {
            T result = action.get();
            transactionManager.commit(status);
            return result;
        } catch (Exception e) {
            transactionManager.rollback(status);
            throw e;
        }
    }

    /**
     * Creates a savepoint within the current transaction.
     *
     * @return the transaction status with savepoint
     */
    public TransactionStatus createSavepoint() {
        DefaultTransactionDefinition def = new DefaultTransactionDefinition();
        def.setPropagationBehavior(TransactionDefinition.PROPAGATION_NESTED);

        return transactionManager.getTransaction(def);
    }

    /**
     * Rolls back to a savepoint.
     *
     * @param status the transaction status with savepoint
     */
    public void rollbackToSavepoint(TransactionStatus status) {
        transactionManager.rollback(status);
    }

    /**
     * Releases a savepoint.
     *
     * @param status the transaction status with savepoint
     */
    public void releaseSavepoint(TransactionStatus status) {
        transactionManager.commit(status);
    }

    /**
     * Gets the underlying transaction manager.
     */
    public PlatformTransactionManager getTransactionManager() {
        return transactionManager;
    }
}
