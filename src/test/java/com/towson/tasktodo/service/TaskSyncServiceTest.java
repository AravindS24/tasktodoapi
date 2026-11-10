package com.towson.tasktodo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.towson.tasktodo.dto.SourceTaskRecord;
import com.towson.tasktodo.dto.SyncRequest;
import com.towson.tasktodo.entity.SyncLog;
import com.towson.tasktodo.entity.Task;
import com.towson.tasktodo.repository.SyncLogRepository;
import com.towson.tasktodo.repository.TaskRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Tests the source-to-target translation: transformations, validations and run outcomes. */
class TaskSyncServiceTest {

    private TaskRepository taskRepository;
    private SyncLogRepository syncLogRepository;
    private TaskSyncService service;

    @BeforeEach
    void setUp() {
        taskRepository = mock(TaskRepository.class);
        syncLogRepository = mock(SyncLogRepository.class);
        when(syncLogRepository.save(any(SyncLog.class))).thenAnswer(inv -> inv.getArgument(0));
        service = new TaskSyncService(taskRepository, syncLogRepository);
    }

    private static SourceTaskRecord rec(String id, String name, String state, String due) {
        SourceTaskRecord r = new SourceTaskRecord();
        r.setSourceId(id);
        r.setName(name);
        r.setDetails("details");
        r.setState(state);
        r.setDue(due);
        return r;
    }

    private static SyncRequest request(SourceTaskRecord... records) {
        SyncRequest req = new SyncRequest();
        req.setSource("test-source");
        req.setRecords(List.of(records));
        return req;
    }

    @Test
    void allValidRecords_isSuccess_andFieldsAreTransformed() {
        SyncLog log = service.sync(request(rec("A1", " Write report ", "doing", "12/31/2026")));

        assertEquals(SyncLog.Outcome.SUCCESS, log.getOutcome());
        assertEquals(1, log.getLoadedRecords());
        assertEquals(0, log.getFailedRecords());

        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(captor.capture());
        Task saved = captor.getValue();
        assertEquals("Write report", saved.getTitle());              // name trimmed -> title
        assertEquals("details", saved.getDescription());              // details -> description
        assertEquals(Task.Status.IN_PROGRESS, saved.getStatus());     // "doing" -> IN_PROGRESS
        assertEquals(LocalDate.of(2026, 12, 31), saved.getDueDate()); // MM/dd/yyyy -> LocalDate
    }

    @Test
    void stateSynonyms_mapToTargetStatuses() {
        service.sync(request(
                rec("1", "a", "open", null), rec("2", "b", "ACTIVE", null),
                rec("3", "c", "Done", null), rec("4", "d", "", null)));

        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository, times(4)).save(captor.capture());
        List<Task> tasks = captor.getAllValues();
        assertEquals(Task.Status.TODO, tasks.get(0).getStatus());
        assertEquals(Task.Status.IN_PROGRESS, tasks.get(1).getStatus());
        assertEquals(Task.Status.COMPLETED, tasks.get(2).getStatus());
        assertEquals(Task.Status.TODO, tasks.get(3).getStatus()); // blank state defaults to TODO
    }

    @Test
    void mixedBatch_isPartialSuccess_andBadRecordsAreLoggedWithCodes() {
        SyncLog log = service.sync(request(
                rec("OK-1", "Good one", "open", "01/15/2027"),
                rec("BAD-1", "Bad state", "banana", null),
                rec("BAD-2", "Bad date", "open", "13/45/2026"),
                rec("OK-2", "Good two", "done", null)));

        assertEquals(SyncLog.Outcome.PARTIAL_SUCCESS, log.getOutcome());
        assertEquals(4, log.getTotalRecords());
        assertEquals(2, log.getLoadedRecords());
        assertEquals(2, log.getFailedRecords());
        assertEquals("SYNC-102", log.getErrors().get(0).getErrorCode());
        assertEquals("BAD-1", log.getErrors().get(0).getSourceId());
        assertEquals("SYNC-103", log.getErrors().get(1).getErrorCode());
        verify(taskRepository, times(2)).save(any(Task.class)); // bad records never reach the database
    }

    @Test
    void allInvalid_isError_withRunCode002() {
        SyncLog log = service.sync(request(rec("X", "", "open", null), rec(null, "No id", "open", null)));

        assertEquals(SyncLog.Outcome.ERROR, log.getOutcome());
        assertEquals("SYNC-002", log.getErrorCode());
        assertEquals(0, log.getLoadedRecords());
        assertEquals("SYNC-100", log.getErrors().get(0).getErrorCode());
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void emptyBatch_isError_withRunCode001() {
        SyncRequest req = new SyncRequest();
        req.setSource("test-source");
        req.setRecords(List.of());

        SyncLog log = service.sync(req);

        assertEquals(SyncLog.Outcome.ERROR, log.getOutcome());
        assertEquals("SYNC-001", log.getErrorCode());
    }

    @Test
    void duplicateSourceId_inSameBatch_isRejected() {
        SyncLog log = service.sync(request(rec("DUP", "First", "open", null), rec("DUP", "Second", "open", null)));

        assertEquals(SyncLog.Outcome.PARTIAL_SUCCESS, log.getOutcome());
        assertEquals("SYNC-104", log.getErrors().get(0).getErrorCode());
        assertEquals(2, log.getErrors().get(0).getRecordIndex());
    }

    @Test
    void tooLongName_isRejected() {
        SyncLog log = service.sync(request(rec("L1", "x".repeat(101), "open", null)));

        assertEquals("SYNC-101", log.getErrors().get(0).getErrorCode());
    }

    @Test
    void impossibleDate_isRejected() {
        // 02/30 does not exist: strict date parsing must not roll it over to March
        SyncLog log = service.sync(request(rec("D1", "Leap check", "open", "02/30/2026")));

        assertEquals("SYNC-103", log.getErrors().get(0).getErrorCode());
    }

    @Test
    void databaseFailureOnOneRecord_isLoggedAs199_andBatchContinues() {
        when(taskRepository.save(any(Task.class)))
                .thenThrow(new RuntimeException("db down"))
                .thenAnswer(inv -> inv.getArgument(0));

        SyncLog log = service.sync(request(rec("1", "First", "open", null), rec("2", "Second", "open", null)));

        assertEquals(SyncLog.Outcome.PARTIAL_SUCCESS, log.getOutcome());
        assertEquals("SYNC-199", log.getErrors().get(0).getErrorCode());
        assertEquals(1, log.getLoadedRecords());
    }
}
