package com.towson.tasktodo.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

/** One row per rejected record in a sync run, with the reason. */
@Entity
@Table(name = "sync_error_detail")
public class SyncErrorDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sync_log_id")
    private SyncLog syncLog;

    /** Position of the record in the incoming batch, starting at 1. */
    private int recordIndex;

    @Column(length = 100)
    private String sourceId;

    @Column(length = 20)
    private String errorCode;

    @Column(length = 300)
    private String errorMessage;

    public Long getId() { return id; }
    public SyncLog getSyncLog() { return syncLog; }
    public void setSyncLog(SyncLog syncLog) { this.syncLog = syncLog; }
    public int getRecordIndex() { return recordIndex; }
    public void setRecordIndex(int recordIndex) { this.recordIndex = recordIndex; }
    public String getSourceId() { return sourceId; }
    public void setSourceId(String sourceId) { this.sourceId = sourceId; }
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
