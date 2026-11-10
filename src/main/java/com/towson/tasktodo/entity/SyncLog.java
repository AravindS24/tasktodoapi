package com.towson.tasktodo.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** One row per translation/sync run: how many records came in, how many loaded, and the outcome. */
@Entity
@Table(name = "sync_log")
public class SyncLog {

    public enum Outcome { SUCCESS, PARTIAL_SUCCESS, ERROR }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100)
    private String source;

    private LocalDateTime runAt;

    private int totalRecords;
    private int loadedRecords;
    private int failedRecords;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Outcome outcome;

    /** Set when the run is an ERROR (nothing loaded), for example SYNC-001 or SYNC-002. */
    @Column(length = 20)
    private String errorCode;

    @Column(length = 500)
    private String message;

    @OneToMany(mappedBy = "syncLog", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("recordIndex ASC")
    private List<SyncErrorDetail> errors = new ArrayList<>();

    public void addError(SyncErrorDetail detail) {
        detail.setSyncLog(this);
        errors.add(detail);
    }

    public Long getId() { return id; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public LocalDateTime getRunAt() { return runAt; }
    public void setRunAt(LocalDateTime runAt) { this.runAt = runAt; }
    public int getTotalRecords() { return totalRecords; }
    public void setTotalRecords(int totalRecords) { this.totalRecords = totalRecords; }
    public int getLoadedRecords() { return loadedRecords; }
    public void setLoadedRecords(int loadedRecords) { this.loadedRecords = loadedRecords; }
    public int getFailedRecords() { return failedRecords; }
    public void setFailedRecords(int failedRecords) { this.failedRecords = failedRecords; }
    public Outcome getOutcome() { return outcome; }
    public void setOutcome(Outcome outcome) { this.outcome = outcome; }
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public List<SyncErrorDetail> getErrors() { return errors; }
}
