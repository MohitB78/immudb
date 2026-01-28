package com.database.immudb.auditEntities;

import com.database.immudb.enums.ActionResult;
import com.database.immudb.enums.ResourceType;
import lombok.AccessLevel;
import lombok.Data;
import lombok.experimental.FieldDefaults;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
@Document(collection = "audit_events")
public class AuditEvent {

    @Id
    String id;

    String tenantId;

    String userId;

    String sessionId;

    String eventType;

    ResourceType resourceType;

    String resourceId;

    String action;

    ActionResult result;

    AuditDetails details;

    AuditContext context;

    @CreatedDate
    LocalDateTime timestamp;
}
