package com.database.immudb.auditEntities;


import com.database.immudb.enums.EventSource;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AuditContext {
    String ipAddress;

    String userAgent;

    String sessionId;

    String correlationId;

    EventSource source;
    //     GeoLocation location;
    String traceId;
    String spanId;
}

