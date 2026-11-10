package com.towson.tasktodo.service;

import com.towson.tasktodo.dto.SourceTaskRecord;
import com.towson.tasktodo.dto.SyncRequest;
import com.towson.tasktodo.entity.SyncErrorDetail;
import com.towson.tasktodo.entity.SyncLog;
import com.towson.tasktodo.entity.Task;
import com.towson.tasktodo.repository.SyncLogRepository;
import com.towson.tasktodo.repository.TaskRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * Source-to-target translation. For every incoming record it CHECKS, VALIDATES, TRANSFORMS and
 * LOADS it as a Task. A bad record is rejected and logged with an error code; it never stops
 * the rest of the batch. Every run is written to sync_log with one of three outcomes:
 * SUCCESS, PARTIAL_SUCCESS, or ERROR (nothing loaded).
 *
 * Record error codes:
 *   SYNC-100 required field missing     SYNC-101 value too long
 *   SYNC-102 unknown state              SYNC-103 invalid due date
 *   SYNC-104 duplicate sourceId in batch SYNC-105 empty record
 *   SYNC-199 unexpected error while loading
 * Run error codes (outcome ERROR):
 *   SYNC-001 no records provided        SYNC-002 every record was rejected
 */
@Service
public class TaskSyncService {

    private static final DateTimeFormatter SOURCE_DATE =
            DateTimeFormatter.ofPattern("MM/dd/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final TaskRepository taskRepository;
    private final SyncLogRepository syncLogRepository;

    public TaskSyncService(TaskRepository taskRepository, SyncLogRepository syncLogRepository) {
        this.taskRepository = taskRepository;
        this.syncLogRepository = syncLogRepository;
    }

    public SyncLog sync(SyncRequest request) {
        String source = (request == null || isBlank(request.getSource()))
                ? "unknown-source" : request.getSource().trim();
        List<SourceTaskRecord> records = request == null ? null : request.getRecords();

        SyncLog log = new SyncLog();
        log.setSource(truncate(source, 100));
        log.setRunAt(LocalDateTime.now());

        // Check 1: the batch itself
        if (records == null || records.isEmpty()) {
            log.setTotalRecords(0);
            log.setLoadedRecords(0);
            log.setFailedRecords(0);
            log.setOutcome(SyncLog.Outcome.ERROR);
            log.setErrorCode("SYNC-001");
            log.setMessage("No records were provided, so nothing was loaded");
            return syncLogRepository.save(log);
        }

        int loaded = 0;
        Set<String> seenSourceIds = new HashSet<>();

        for (int i = 0; i < records.size(); i++) {
            SourceTaskRecord record = records.get(i);
            try {
                Task task = validateAndTransform(record, seenSourceIds);
                taskRepository.save(task);
                loaded++;
            } catch (RecordException ex) {
                log.addError(detail(i + 1, record, ex.getCode(), ex.getMessage()));
            } catch (RuntimeException ex) {
                log.addError(detail(i + 1, record, "SYNC-199", "Unexpected error while loading this record"));
            }
        }

        int total = records.size();
        int failed = total - loaded;
        log.setTotalRecords(total);
        log.setLoadedRecords(loaded);
        log.setFailedRecords(failed);

        if (failed == 0) {
            log.setOutcome(SyncLog.Outcome.SUCCESS);
            log.setMessage("All " + total + " records were transformed and loaded");
        } else if (loaded == 0) {
            log.setOutcome(SyncLog.Outcome.ERROR);
            log.setErrorCode("SYNC-002");
            log.setMessage("Nothing was loaded: all " + total + " records were rejected");
        } else {
            log.setOutcome(SyncLog.Outcome.PARTIAL_SUCCESS);
            log.setMessage(loaded + " of " + total + " records were loaded; " + failed
                    + " were rejected (see error details)");
        }
        return syncLogRepository.save(log);
    }

    /** Checks, validations and transformations for one record. Throws RecordException if bad. */
    private Task validateAndTransform(SourceTaskRecord r, Set<String> seenSourceIds) {
        if (r == null) {
            throw new RecordException("SYNC-105", "Record is empty");
        }
        if (isBlank(r.getSourceId())) {
            throw new RecordException("SYNC-100", "sourceId is required");
        }
        String sourceId = r.getSourceId().trim();
        if (!seenSourceIds.add(sourceId)) {
            throw new RecordException("SYNC-104", "Duplicate sourceId '" + sourceId + "' in this batch");
        }
        if (isBlank(r.getName())) {
            throw new RecordException("SYNC-100", "name is required");
        }
        String title = r.getName().trim();
        if (title.length() > 100) {
            throw new RecordException("SYNC-101", "name is longer than 100 characters");
        }
        String description = isBlank(r.getDetails()) ? null : r.getDetails().trim();
        if (description != null && description.length() > 500) {
            throw new RecordException("SYNC-101", "details is longer than 500 characters");
        }

        Task task = new Task();
        task.setTitle(title);                          // name    -> title
        task.setDescription(description);              // details -> description
        task.setStatus(toStatus(r.getState()));        // state   -> status
        task.setDueDate(toDate(r.getDue()));           // due     -> dueDate
        return task;
    }

    private Task.Status toStatus(String state) {
        if (isBlank(state)) {
            return Task.Status.TODO; // transformation: a missing state defaults to TODO
        }
        String key = state.trim().toLowerCase().replace('-', '_').replace(' ', '_');
        return switch (key) {
            case "open", "todo", "to_do", "new" -> Task.Status.TODO;
            case "in_progress", "active", "doing", "started" -> Task.Status.IN_PROGRESS;
            case "done", "closed", "complete", "completed", "finished" -> Task.Status.COMPLETED;
            default -> throw new RecordException("SYNC-102", "Unknown state '" + state.trim() + "'");
        };
    }

    private LocalDate toDate(String due) {
        if (isBlank(due)) {
            return null;
        }
        try {
            return LocalDate.parse(due.trim(), SOURCE_DATE);
        } catch (DateTimeParseException ex) {
            throw new RecordException("SYNC-103", "due '" + due.trim() + "' is not a real date in MM/dd/yyyy format");
        }
    }

    private SyncErrorDetail detail(int index, SourceTaskRecord record, String code, String message) {
        SyncErrorDetail d = new SyncErrorDetail();
        d.setRecordIndex(index);
        d.setSourceId(record == null ? null : truncate(record.getSourceId(), 100));
        d.setErrorCode(code);
        d.setErrorMessage(truncate(message, 300));
        return d;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    /** A record-level problem with its error code. */
    private static class RecordException extends RuntimeException {
        private final String code;

        RecordException(String code, String message) {
            super(message);
            this.code = code;
        }

        String getCode() {
            return code;
        }
    }
}
