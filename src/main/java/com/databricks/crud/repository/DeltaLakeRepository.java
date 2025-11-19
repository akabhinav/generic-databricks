package com.databricks.crud.repository;

import com.databricks.crud.delta.MergeBuilder;
import com.databricks.crud.delta.TableHistory;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Delta Lake specific operations.
 * Provides time travel, merge, optimize, and vacuum capabilities.
 *
 * @param <T>  the entity type
 * @param <ID> the primary key type
 */
public interface DeltaLakeRepository<T, ID> extends DatabricksRepository<T, ID> {

    // Time Travel Operations

    /**
     * Finds an entity at a specific table version.
     *
     * @param id      the primary key
     * @param version the table version
     * @return an Optional containing the entity at that version
     */
    Optional<T> findByIdAtVersion(ID id, long version);

    /**
     * Finds all entities at a specific table version.
     *
     * @param version the table version
     * @return list of entities at that version
     */
    List<T> findAllAtVersion(long version);

    /**
     * Finds an entity at a specific timestamp.
     *
     * @param id        the primary key
     * @param timestamp the timestamp
     * @return an Optional containing the entity at that timestamp
     */
    Optional<T> findByIdAtTimestamp(ID id, Instant timestamp);

    /**
     * Finds all entities at a specific timestamp.
     *
     * @param timestamp the timestamp
     * @return list of entities at that timestamp
     */
    List<T> findAllAtTimestamp(Instant timestamp);

    /**
     * Gets the current table version.
     *
     * @return the current version number
     */
    long getCurrentVersion();

    /**
     * Gets the table history.
     *
     * @return list of table history entries
     */
    List<TableHistory> getHistory();

    /**
     * Gets the table history with a limit.
     *
     * @param limit maximum number of history entries
     * @return list of table history entries
     */
    List<TableHistory> getHistory(int limit);

    // Merge Operations

    /**
     * Creates a merge builder for upsert operations.
     *
     * @return a new MergeBuilder instance
     */
    MergeBuilder<T> merge();

    /**
     * Performs an upsert (merge) operation.
     * Inserts if not exists, updates if exists.
     *
     * @param entity       the entity to upsert
     * @param matchColumns columns to match on
     * @return the upserted entity
     */
    T upsert(T entity, String... matchColumns);

    /**
     * Performs a batch upsert operation.
     *
     * @param entities     the entities to upsert
     * @param matchColumns columns to match on
     * @return list of upserted entities
     */
    List<T> upsertAll(List<T> entities, String... matchColumns);

    // Table Maintenance

    /**
     * Optimizes the table by compacting small files.
     *
     * @return optimization statistics
     */
    OptimizeResult optimize();

    /**
     * Optimizes the table with Z-ORDER on specified columns.
     *
     * @param zOrderColumns columns for Z-ORDER optimization
     * @return optimization statistics
     */
    OptimizeResult optimize(String... zOrderColumns);

    /**
     * Optimizes specific partitions.
     *
     * @param partitionFilter partition filter expression
     * @return optimization statistics
     */
    OptimizeResult optimizeWhere(String partitionFilter);

    /**
     * Vacuums the table to remove old files.
     * Uses default retention period.
     *
     * @return vacuum statistics
     */
    VacuumResult vacuum();

    /**
     * Vacuums the table with specified retention period.
     *
     * @param retentionHours retention period in hours
     * @return vacuum statistics
     */
    VacuumResult vacuum(int retentionHours);

    /**
     * Describes the table details.
     *
     * @return table details
     */
    TableDetails describeDetail();

    /**
     * Result of optimize operation.
     */
    record OptimizeResult(
        long numFilesAdded,
        long numFilesRemoved,
        long sizeOfDataCompacted,
        long numPartitionsOptimized,
        boolean zOrderApplied
    ) {}

    /**
     * Result of vacuum operation.
     */
    record VacuumResult(
        long numFilesDeleted,
        long sizeFreed
    ) {}

    /**
     * Table details from DESCRIBE DETAIL.
     */
    record TableDetails(
        String format,
        String id,
        String name,
        String description,
        String location,
        Instant createdAt,
        Instant lastModified,
        String partitionColumns,
        long numFiles,
        long sizeInBytes,
        Object properties,
        Long minReaderVersion,
        Long minWriterVersion
    ) {}
}
