package com.database.immudb.dto;

import com.database.immudb.auditEntities.AuditContext;
import com.database.immudb.auditEntities.AuditDetails;
import com.database.immudb.enums.ActionResult;
import com.database.immudb.enums.ResourceType;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class  AuditEventDTO {

    String id; // UUID

    String tenantId;

    String userId;

    String sessionId;

    String eventType;

    ResourceType resourceType;

    String resourceId;

    String action;

    ActionResult result;

    // Complex objects stored as JSON
    AuditDetails details;

    AuditContext context;

    LocalDateTime timestamp;
}
