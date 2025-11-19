package com.databricks.crud.metrics;

import com.databricks.crud.config.DatabricksProperties;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Collects metrics for Databricks CRUD operations.
 */
public class DatabricksMetricsCollector {

    private final DatabricksProperties properties;
    private MeterRegistry meterRegistry;
    private final ConcurrentHashMap<String, Timer> timers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Counter> counters = new ConcurrentHashMap<>();

    public DatabricksMetricsCollector(DatabricksProperties properties) {
        this.properties = properties;
    }

    @Autowired(required = false)
    public void setMeterRegistry(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    /**
     * Records the execution time of an operation.
     *
     * @param operation the operation name
     * @param entityType the entity type
     * @param duration the execution duration
     */
    public void recordExecutionTime(String operation, String entityType, Duration duration) {
        if (!properties.getMetrics().isEnabled() || meterRegistry == null) {
            return;
        }

        String name = properties.getMetrics().getPrefix() + ".operation.duration";
        Timer timer = timers.computeIfAbsent(name + "." + operation + "." + entityType, k ->
            Timer.builder(name)
                .tag("operation", operation)
                .tag("entity", entityType)
                .description("Duration of CRUD operations")
                .register(meterRegistry)
        );

        timer.record(duration);
    }

    /**
     * Records a timed operation.
     */
    public <T> T recordTimed(String operation, String entityType, Supplier<T> action) {
        if (!properties.getMetrics().isEnabled() || meterRegistry == null) {
            return action.get();
        }

        long start = System.nanoTime();
        try {
            return action.get();
        } finally {
            Duration duration = Duration.ofNanos(System.nanoTime() - start);
            recordExecutionTime(operation, entityType, duration);
        }
    }

    /**
     * Increments a counter for an operation.
     */
    public void incrementCounter(String operation, String entityType) {
        if (!properties.getMetrics().isEnabled() || meterRegistry == null) {
            return;
        }

        String name = properties.getMetrics().getPrefix() + ".operation.count";
        Counter counter = counters.computeIfAbsent(name + "." + operation + "." + entityType, k ->
            Counter.builder(name)
                .tag("operation", operation)
                .tag("entity", entityType)
                .description("Count of CRUD operations")
                .register(meterRegistry)
        );

        counter.increment();
    }

    /**
     * Records the number of rows affected by an operation.
     */
    public void recordRowsAffected(String operation, String entityType, long rows) {
        if (!properties.getMetrics().isEnabled() || meterRegistry == null) {
            return;
        }

        String name = properties.getMetrics().getPrefix() + ".rows.affected";
        Counter counter = counters.computeIfAbsent(name + "." + operation + "." + entityType, k ->
            Counter.builder(name)
                .tag("operation", operation)
                .tag("entity", entityType)
                .description("Number of rows affected")
                .register(meterRegistry)
        );

        counter.increment(rows);
    }

    /**
     * Records an error.
     */
    public void recordError(String operation, String entityType, String errorType) {
        if (!properties.getMetrics().isEnabled() || meterRegistry == null) {
            return;
        }

        String name = properties.getMetrics().getPrefix() + ".errors";
        Counter counter = counters.computeIfAbsent(name + "." + operation + "." + entityType + "." + errorType, k ->
            Counter.builder(name)
                .tag("operation", operation)
                .tag("entity", entityType)
                .tag("error", errorType)
                .description("Count of errors")
                .register(meterRegistry)
        );

        counter.increment();
    }
}
