package com.towson.tasktodo.controller;

import com.towson.tasktodo.dto.SyncRequest;
import com.towson.tasktodo.entity.SyncLog;
import com.towson.tasktodo.exception.SyncLogNotFoundException;
import com.towson.tasktodo.repository.SyncLogRepository;
import com.towson.tasktodo.service.TaskSyncService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/sync")
public class SyncController {

    private final TaskSyncService syncService;
    private final SyncLogRepository syncLogRepository;

    public SyncController(TaskSyncService syncService, SyncLogRepository syncLogRepository) {
        this.syncService = syncService;
        this.syncLogRepository = syncLogRepository;
    }

    /**
     * Runs a translation/sync. The HTTP status tells the caller the outcome at a glance:
     * 200 SUCCESS, 207 PARTIAL_SUCCESS, 422 ERROR (nothing loaded).
     */
    @PostMapping
    public ResponseEntity<SyncLog> run(@RequestBody SyncRequest request) {
        SyncLog log = syncService.sync(request);
        HttpStatus status = switch (log.getOutcome()) {
            case SUCCESS -> HttpStatus.OK;
            case PARTIAL_SUCCESS -> HttpStatus.valueOf(207);
            case ERROR -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
        return ResponseEntity.status(status).body(log);
    }

    @GetMapping("/logs")
    public List<SyncLog> recentLogs() {
        return syncLogRepository.findTop20ByOrderByRunAtDesc();
    }

    @GetMapping("/logs/{id}")
    public SyncLog getLog(@PathVariable Long id) {
        return syncLogRepository.findById(id).orElseThrow(() -> new SyncLogNotFoundException(id));
    }
}
