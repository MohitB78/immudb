package com.database.immudb.controller;

import com.database.immudb.dto.AuditEventDTO;
import com.database.immudb.service.AuditEventSqlService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/audit-events")
@RequiredArgsConstructor
public class AuditEventController {

    private final AuditEventSqlService auditEventSqlService;

    @PostMapping
    public ResponseEntity<AuditEventDTO> createAuditEvent(@RequestBody AuditEventDTO auditEventDTO) {
        try {
            log.info("Creating audit event in SQL: {}", auditEventDTO);
            AuditEventDTO savedEvent = auditEventSqlService.saveAuditEvent(auditEventDTO);
            return ResponseEntity.status(HttpStatus.CREATED).body(savedEvent);
        } catch (Exception e) {
            log.error("Error creating audit event in SQL", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/kv")
    public ResponseEntity<AuditEventDTO> createAuditEventKV(@RequestBody AuditEventDTO auditEventDTO) {
        try {
            log.info("Creating audit event in KV store: {}", auditEventDTO);
            AuditEventDTO savedEvent = auditEventSqlService.saveAuditEventKV(auditEventDTO);
            return ResponseEntity.status(HttpStatus.CREATED).body(savedEvent);
        } catch (Exception e) {
            log.error("Error creating audit event in KV store", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }


}
