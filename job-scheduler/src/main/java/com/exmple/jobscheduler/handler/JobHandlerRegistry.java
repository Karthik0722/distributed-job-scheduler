package com.example.jobscheduler.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry of all runnable job handlers.
 * Add new handlers here by calling register() or via Spring DI.
 */
@Component
@Slf4j
public class JobHandlerRegistry {

    private final Map<String, JobHandler> handlers = new ConcurrentHashMap<>();

    public JobHandlerRegistry() {
        // Register built-in sample handler
        register("SAMPLE_JOB", params -> {
            log.info("[SAMPLE_JOB] Executing with params: {}", params);
            Thread.sleep(500); // Simulate work
            log.info("[SAMPLE_JOB] Completed successfully");
        });

        register("REPORT_JOB", params -> {
            log.info("[REPORT_JOB] Generating report with params: {}", params);
            Thread.sleep(1000);
            log.info("[REPORT_JOB] Report generated");
        });

        register("CLEANUP_JOB", params -> {
            log.info("[CLEANUP_JOB] Running cleanup with params: {}", params);
            Thread.sleep(300);
            log.info("[CLEANUP_JOB] Cleanup completed");
        });

        // Register a flaky job for testing retries
        register("FLAKY_JOB", params -> {
            log.warn("[FLAKY_JOB] This job randomly fails for retry testing");
            if (Math.random() < 0.7) {
                throw new RuntimeException("FLAKY_JOB: Simulated random failure");
            }
            log.info("[FLAKY_JOB] Succeeded this time");
        });
    }

    public void register(String key, JobHandler handler) {
        handlers.put(key, handler);
        log.info("Registered job handler: {}", key);
    }

    public JobHandler getHandler(String key) {
        JobHandler handler = handlers.get(key);
        if (handler == null) {
            throw new IllegalArgumentException("No job handler found for key: " + key);
        }
        return handler;
    }

    public boolean hasHandler(String key) {
        return handlers.containsKey(key);
    }

    @FunctionalInterface
    public interface JobHandler {
        void execute(String params) throws Exception;
    }
}
