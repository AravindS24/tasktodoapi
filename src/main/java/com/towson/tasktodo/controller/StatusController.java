package com.towson.tasktodo.controller;

import com.towson.tasktodo.entity.SyncLog;
import com.towson.tasktodo.repository.SyncLogRepository;
import com.towson.tasktodo.repository.TaskRepository;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** GET /status: the data behind the status dashboard. */
@RestController
public class StatusController {

    private final TaskRepository taskRepository;
    private final SyncLogRepository syncLogRepository;

    public StatusController(TaskRepository taskRepository, SyncLogRepository syncLogRepository) {
        this.taskRepository = taskRepository;
        this.syncLogRepository = syncLogRepository;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("api", "UP");
        result.put("timestamp", LocalDateTime.now().toString());

        try {
            result.put("taskCount", taskRepository.count());
            result.put("database", "UP");

            Map<String, Object> sync = new LinkedHashMap<>();
            long success = syncLogRepository.countByOutcome(SyncLog.Outcome.SUCCESS);
            long partial = syncLogRepository.countByOutcome(SyncLog.Outcome.PARTIAL_SUCCESS);
            long error = syncLogRepository.countByOutcome(SyncLog.Outcome.ERROR);
            sync.put("totalRuns", success + partial + error);
            sync.put("success", success);
            sync.put("partialSuccess", partial);
            sync.put("error", error);
            result.put("sync", sync);

            Map<String, Object> last = null;
            SyncLog latest = syncLogRepository.findFirstByOrderByRunAtDesc().orElse(null);
            if (latest != null) {
                last = new LinkedHashMap<>();
                last.put("id", latest.getId());
                last.put("runAt", latest.getRunAt().toString());
                last.put("source", latest.getSource());
                last.put("outcome", latest.getOutcome().name());
                last.put("total", latest.getTotalRecords());
                last.put("loaded", latest.getLoadedRecords());
                last.put("failed", latest.getFailedRecords());
            }
            result.put("lastSync", last);
        } catch (Exception ex) {
            result.put("database", "DOWN");
        }
        return result;
    }
}
