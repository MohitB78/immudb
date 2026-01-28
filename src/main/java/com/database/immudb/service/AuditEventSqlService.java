package com.database.immudb.service;

import com.database.immudb.auditEntities.AuditContext;
import com.database.immudb.auditEntities.AuditDetails;
import com.database.immudb.dto.AuditEventDTO;
import com.database.immudb.enums.ActionResult;
import com.database.immudb.enums.ResourceType;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.codenotary.immudb4j.ImmuClient;
import io.codenotary.immudb4j.sql.SQLQueryResult;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import io.codenotary.immudb4j.Entry;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditEventSqlService {

    private static final String KV_KEY_PREFIX = "audit_event:";
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ImmuClient immuClient;
    private final ObjectMapper objectMapper;

    private volatile boolean tableVerified = false;

    @PostConstruct
    public void createTable() {
        try {
            log.info("=== AuditEventSqlService @PostConstruct - Starting table creation ===");
            ensureTableExists();
         //   verifyTableExists();
            tableVerified = true; // Mark table as verified after successful creation
            log.info("=== AuditEventSqlService initialization complete ===");
        } catch (Exception e) {
            log.error("=== CRITICAL: Failed to initialize AuditEventSqlService ===", e);
            tableVerified = false; // Ensure we retry on first insert
        }
    }

    /**
     * Verify that the audit_events table exists
     */
    private void verifyTableExists() {
        try {
            String verifySQL = "SELECT COUNT(*) FROM audit_events;";
            immuClient.beginTransaction();
            immuClient.sqlQuery(verifySQL);
            immuClient.commitTransaction();

            log.info("Verified: 'audit_events' table exists and is accessible");
        } catch (Exception e) {
            log.error("Table verification failed - table may not exist or not accessible: {}", e.getMessage());
        }
    }

    /**
     * Create audit_events table on startup if it doesn't exist
     * Approach 1: Try without transaction first (standard DDL auto-commit)
     * Approach 2: If that fails, try with explicit transaction
     */
    private void ensureTableExists() {
        String createTableSQL =
                "CREATE TABLE IF NOT EXISTS audit_events (" +
                        "id VARCHAR[36], " +
                        "tenantId VARCHAR[100], " +
                        "userId VARCHAR[100], " +
                        "sessionId VARCHAR[100], " +
                        "eventType VARCHAR[100], " +
                        "resourceType VARCHAR[50], " +
                        "resourceId VARCHAR[100], " +
                        "action VARCHAR[100], " +
                        "result VARCHAR[50], " +
                        "details JSON, " +
                        "context JSON, " +
                        "timestamp TIMESTAMP, " +
                        "PRIMARY KEY (id)" +
                        ")";

        // Approach 1: Try without transaction (DDL auto-commit)
        try {
            log.info("Attempting to create table 'audit_events' without transaction...");
            immuClient.sqlExec(createTableSQL);
            log.info("Table 'audit_events' created or already exists (without transaction)");
            return;
        } catch (Exception e) {
            log.warn("Failed to create table without transaction: {}. Trying with transaction...", e.getMessage());
        }

        // Approach 2: Try with explicit transaction
        try {
            log.info("Attempting to create table 'audit_events' with transaction...");
            immuClient.beginTransaction();
            immuClient.sqlExec(createTableSQL);
            immuClient.commitTransaction();
            log.info("Table 'audit_events' created or already exists (with transaction)");
        } catch (Exception e) {
            log.error("Failed to create audit_events table: {}", e.getMessage(), e);
            // Rollback on failure
            try {
                immuClient.rollbackTransaction();
            } catch (Exception rollbackEx) {
                log.debug("Rollback failed or not needed: {}", rollbackEx.getMessage());
            }
            throw new RuntimeException("Failed to create audit_events table", e);
        }
    }

    /**
     * Ensure table exists (lazy check with caching)
     * This is called before each insert as a safety mechanism
     */
    private void ensureTableExistsIfNeeded() {
        if (tableVerified) {
            return; // Table already verified to exist
        }

        synchronized (this) {
            if (tableVerified) {
                return; // Double-check after acquiring lock
            }

            log.info("Performing lazy table existence check...");
            try {
                // Quick check if table exists
                String checkSQL = "SELECT COUNT(*) FROM audit_events LIMIT 1;";
                immuClient.sqlQuery(checkSQL);
                tableVerified = true;
                log.info("Table 'audit_events' verified to exist (lazy check)");
            } catch (Exception e) {
                log.warn("Table does not exist, creating it now: {}", e.getMessage());
                ensureTableExists();
                tableVerified = true;
            }
        }
    }

    /**
     * Save audit event to ImmuDB SQL table
     */
    public AuditEventDTO saveAuditEvent(AuditEventDTO eventDTO) {
        // Ensure table exists before attempting insert (safety check)
     //   ensureTableExistsIfNeeded();

        try {
            log.info("Saving audit event to ImmuDB SQL table: {}", eventDTO);

            // Generate UUID if not provided
            if (eventDTO.getId() == null || eventDTO.getId().isEmpty()) {
                eventDTO.setId(UUID.randomUUID().toString());
            }

            // Set timestamp if not provided
            if (eventDTO.getTimestamp() == null) {
                eventDTO.setTimestamp(LocalDateTime.now());
            }

            // Begin transaction
            immuClient.beginTransaction();

            // Convert complex objects to JSON
            String detailsJson = eventDTO.getDetails() != null ?
                    objectMapper.writeValueAsString(eventDTO.getDetails()) : "null";
            String contextJson = eventDTO.getContext() != null ?
                    objectMapper.writeValueAsString(eventDTO.getContext()) : "null";

            // Format timestamp with explicit CAST
            String timestampValue = String.format("CAST('%s' AS TIMESTAMP)",
                    eventDTO.getTimestamp().format(TIMESTAMP_FORMATTER));

            // Format JSON values with CAST
            String detailsValue = String.format("CAST('%s' AS JSON)", escapeString(detailsJson));
            String contextValue = String.format("CAST('%s' AS JSON)", escapeString(contextJson));

            String insertSQL = String.format(
                    "INSERT INTO audit_events (id, tenantId, userId, sessionId, eventType, resourceType, resourceId, action, result, details, context, timestamp) " +
                    "VALUES ('%s', '%s', '%s', '%s', '%s', '%s', '%s', '%s', '%s', %s, %s, %s);",
                    eventDTO.getId(),
                    escapeString(eventDTO.getTenantId()),
                    escapeString(eventDTO.getUserId()),
                    escapeString(eventDTO.getSessionId()),
                    escapeString(eventDTO.getEventType()),
                    eventDTO.getResourceType() != null ? eventDTO.getResourceType().name() : null,
                    escapeString(eventDTO.getResourceId()),
                    escapeString(eventDTO.getAction()),
                    eventDTO.getResult() != null ? eventDTO.getResult().name() : null,
                    detailsValue,  // JSON with CAST
                    contextValue,  // JSON with CAST
                    timestampValue  // TIMESTAMP with CAST
            );

            log.info("Executing SQL: {}", insertSQL);
            immuClient.sqlExec(insertSQL);

            // Commit transaction
            immuClient.commitTransaction();

            log.info("Audit event saved successfully with id: {}", eventDTO.getId());
            return eventDTO;

        } catch (Exception e) {
            log.error("Failed to save audit event to ImmuDB SQL table", e);
            // Rollback transaction
            try {
                immuClient.rollbackTransaction();
                log.info("Transaction rolled back successfully");
            } catch (Exception rollbackEx) {
                log.debug("Rollback not needed or failed: {}", rollbackEx.getMessage());
            }

            throw new RuntimeException("Failed to save audit event to ImmuDB SQL table", e);
        }
    }
    private String escapeString(String value) {
        if (value == null) {
            return null;
        }
        return value.replace("'", "''");
    }


    public AuditEventDTO saveAuditEventKV(AuditEventDTO eventDTO) {
        try {
            // Generate UUID if not provided
            if (eventDTO.getId() == null || eventDTO.getId().isEmpty()) {
                eventDTO.setId(UUID.randomUUID().toString());
            }

            // Set timestamp if not provided
            if (eventDTO.getTimestamp() == null) {
                eventDTO.setTimestamp(LocalDateTime.now());
            }

            // Create key with prefix
            String key = KV_KEY_PREFIX + eventDTO.getId();

            // Serialize entire DTO to JSON
            String jsonValue = objectMapper.writeValueAsString(eventDTO);

            log.info("Saving audit event to ImmuDB KV store with key: {}", key);

            // Store in ImmuDB key-value store
            immuClient.set(
                    key.getBytes(StandardCharsets.UTF_8),
                    jsonValue.getBytes(StandardCharsets.UTF_8)
            );

            log.info("Audit event saved successfully to KV store with id: {}", eventDTO.getId());
            return eventDTO;

        } catch (Exception e) {
            log.error("Failed to save audit event to ImmuDB KV store", e);
            throw new RuntimeException("Failed to save audit event to ImmuDB KV store", e);
        }
    }

}
