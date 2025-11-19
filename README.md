# Generic Databricks CRUD Service

An enterprise-grade Spring Boot library that provides generic CRUD operations for Databricks tables with MyBatis integration. This solution is framework-agnostic, allowing any team to integrate it into their applications with minimal configuration.

## Features

### Core Functionality
- **Standard CRUD Operations** - Create, Read, Update, Delete for Databricks tables
- **Batch Operations** - High-volume data processing with configurable batch sizes
- **Dynamic Queries** - Specification pattern and fluent query builder API
- **Transaction Management** - Spring declarative and programmatic transaction support
- **Multi-Catalog Support** - Work with multiple catalogs and schemas
- **Delta Lake Operations** - MERGE, time travel, OPTIMIZE, VACUUM

### Enterprise Features
- **Connection Pooling** - HikariCP integration for connection management
- **Query Caching** - Caffeine cache support
- **Metrics & Monitoring** - Micrometer integration with Spring Boot Actuator
- **Retry & Circuit Breaker** - Resilience4j integration
- **Security** - SSL/TLS, token-based and OAuth authentication

## Requirements

- Java 17+
- Spring Boot 3.x
- Databricks workspace with SQL warehouse

## Installation

Add the dependency to your `pom.xml`:

```xml
<dependency>
    <groupId>com.databricks</groupId>
    <artifactId>generic-databricks-crud</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

## Quick Start

### 1. Configure Databricks Connection

```yaml
databricks:
  default-catalog: main
  default-schema: default
  default-workspace: production

  workspaces:
    production:
      host: your-workspace.cloud.databricks.com
      http-path: /sql/1.0/warehouses/your-warehouse-id
      token: ${DATABRICKS_TOKEN}
      catalog: main
      schema: default
```

### 2. Define Your Entity

```java
@DatabricksTable(name = "users", enableAudit = true)
public class User {

    @DatabricksId(strategy = GenerationType.UUID)
    private String id;

    @DatabricksColumn(nullable = false)
    private String email;

    @DatabricksColumn
    private String name;

    @Version
    private Long version;

    @CreatedAt
    private Instant createdAt;

    @UpdatedAt
    private Instant updatedAt;

    // Getters and setters
}
```

### 3. Use the Repository

```java
@Service
public class UserService {

    private final DatabricksRepository<User, String> userRepository;

    public UserService(DatabricksRepositoryFactory factory) {
        this.userRepository = factory.getRepository(User.class);
    }

    public User createUser(User user) {
        return userRepository.save(user);
    }

    public Optional<User> findUser(String id) {
        return userRepository.findById(id);
    }

    public List<User> findActiveUsers() {
        return userRepository.findAll(spec ->
            spec.where("status = 'active'")
        );
    }

    public Page<User> searchUsers(String keyword, int page, int size) {
        return userRepository.query()
            .whereLike("name", "%" + keyword + "%")
            .orderByDesc("created_at")
            .limit(size)
            .offset(page * size)
            .build();
    }
}
```

## Core Annotations

| Annotation | Description |
|------------|-------------|
| `@DatabricksTable` | Marks a class as a Databricks table entity |
| `@DatabricksColumn` | Maps a field to a table column |
| `@DatabricksId` | Marks a field as the primary key |
| `@Version` | Enables optimistic locking |
| `@CreatedAt` | Auto-populates creation timestamp |
| `@UpdatedAt` | Auto-populates update timestamp |
| `@CreatedBy` | Auto-populates creator identifier |
| `@UpdatedBy` | Auto-populates updater identifier |
| `@Transient` | Excludes field from persistence |
| `@Embedded` | Embeds another object's fields |

## Repository Interfaces

### CrudRepository
Basic CRUD operations:
```java
T save(T entity);
T update(T entity);
Optional<T> findById(ID id);
List<T> findAll();
boolean deleteById(ID id);
long count();
```

### BatchRepository
Batch operations:
```java
List<T> saveAll(Iterable<T> entities);
int batchInsert(List<T> entities, int batchSize);
int batchUpdate(List<T> entities);
int batchDelete(List<ID> ids);
```

### QueryRepository
Complex queries with pagination:
```java
List<T> findAll(Specification<T> spec);
Page<T> findAll(int page, int size, Sort sort);
QueryBuilder<T> query();
```

### DeltaLakeRepository
Delta Lake specific operations:
```java
Optional<T> findByIdAtVersion(ID id, long version);
List<T> findAllAtTimestamp(Instant timestamp);
T upsert(T entity, String... matchColumns);
MergeBuilder<T> merge();
OptimizeResult optimize(String... zOrderColumns);
VacuumResult vacuum(int retentionHours);
```

## Query Builder

The fluent query builder provides a type-safe way to construct complex queries:

```java
List<User> users = repository.query()
    .select("id", "name", "email")
    .whereEqual("status", "active")
    .whereBetween("age", 18, 65)
    .whereIn("role", Arrays.asList("admin", "user"))
    .leftJoin("profiles p", "users.id = p.user_id")
    .groupBy("department")
    .having("COUNT(*) > 10")
    .orderByDesc("created_at")
    .limit(100)
    .build();
```

## Specifications

Use specifications for dynamic queries:

```java
Specification<User> activeUsers = (builder) ->
    builder.equal("status", "active");

Specification<User> recentUsers = (builder) ->
    builder.greaterThan("created_at", oneWeekAgo);

List<User> results = repository.findAll(
    activeUsers.and(recentUsers)
);
```

## Delta Lake Operations

### Time Travel
```java
// Query at specific version
Optional<User> user = deltaRepository.findByIdAtVersion(id, 10);

// Query at specific timestamp
List<User> users = deltaRepository.findAllAtTimestamp(
    Instant.parse("2024-01-01T00:00:00Z")
);

// Get table history
List<TableHistory> history = deltaRepository.getHistory(100);
```

### Merge (Upsert)
```java
// Simple upsert
User user = deltaRepository.upsert(user, "email");

// Custom merge
deltaRepository.merge()
    .on("id")
    .updateColumns("name", "email", "updated_at")
    .whenMatched("target.status != 'locked'")
    .execute(user);
```

### Table Maintenance
```java
// Optimize with Z-ORDER
OptimizeResult result = deltaRepository.optimize("date", "user_id");

// Vacuum old files
VacuumResult vacuumResult = deltaRepository.vacuum(168); // 7 days
```

## Configuration Reference

### Connection Pool
```yaml
databricks:
  connection-pool:
    maximum-pool-size: 10
    minimum-idle: 5
    connection-timeout: 30s
    idle-timeout: 10m
    max-lifetime: 30m
    validation-timeout: 5s
    leak-detection-threshold: 2m
```

### Query Settings
```yaml
databricks:
  query:
    timeout: 5m
    fetch-size: 1000
    batch-size: 1000
    max-rows: 10000
    log-sql: false
    log-slow-queries: true
    slow-query-threshold: 5s
```

### Retry Configuration
```yaml
databricks:
  retry:
    enabled: true
    max-attempts: 3
    initial-backoff: 500ms
    max-backoff: 5s
    backoff-multiplier: 2.0
```

### Multiple Workspaces
```yaml
databricks:
  workspaces:
    production:
      host: prod.cloud.databricks.com
      http-path: /sql/1.0/warehouses/prod
      token: ${PROD_TOKEN}

    development:
      host: dev.cloud.databricks.com
      http-path: /sql/1.0/warehouses/dev
      token: ${DEV_TOKEN}
```

## Transaction Management

### Declarative (Spring)
```java
@Transactional
public void transferFunds(String from, String to, BigDecimal amount) {
    // Operations are automatically wrapped in a transaction
}
```

### Programmatic
```java
@Autowired
private DatabricksTransactionManager txManager;

public void complexOperation() {
    txManager.executeInTransaction(() -> {
        // Multiple operations in one transaction
        repository.save(entity1);
        repository.update(entity2);
        return null;
    });
}
```

## Metrics & Monitoring

The library automatically exposes metrics when `databricks.metrics.enabled=true`:

- `databricks.crud.operation.duration` - Operation timing
- `databricks.crud.operation.count` - Operation counts
- `databricks.crud.rows.affected` - Rows affected per operation
- `databricks.crud.errors` - Error counts by type

Access via Spring Boot Actuator:
```
GET /actuator/metrics/databricks.crud.operation.duration
```

## Exception Handling

Custom exception hierarchy for better error handling:

```java
try {
    repository.save(entity);
} catch (ConnectionException e) {
    // Handle connection issues
} catch (QueryException e) {
    // Handle query errors
} catch (OptimisticLockException e) {
    // Handle concurrent modification
} catch (DatabricksException e) {
    // Handle other Databricks errors
}
```

## Best Practices

1. **Use Batch Operations** for bulk data processing
2. **Enable Optimistic Locking** for concurrent updates
3. **Configure Appropriate Pool Size** based on workload
4. **Use Specifications** for complex, reusable queries
5. **Enable Metrics** for production monitoring
6. **Configure Retry** for transient failures
7. **Use Time Travel** for debugging and auditing

## Contributing

Please read our contributing guidelines before submitting pull requests.

## License

This project is licensed under the Apache License 2.0.
