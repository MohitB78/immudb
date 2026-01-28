package com.database.immudb.auditEntities;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AuditDetails {

    Map<String, Object> after;

    Map<String, Object> before;

    Map<String, Object> changes;

    String reason;

    Map<String, Object> metadata;
}

