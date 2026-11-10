package com.towson.tasktodo.dto;

import java.util.List;

/** Body of POST /sync: the name of the source system and the batch of records to translate. */
public class SyncRequest {

    private String source;
    private List<SourceTaskRecord> records;

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public List<SourceTaskRecord> getRecords() { return records; }
    public void setRecords(List<SourceTaskRecord> records) { this.records = records; }
}
