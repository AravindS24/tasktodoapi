package com.towson.tasktodo.dto;

/**
 * One record as it arrives from the SOURCE system. Field names and formats differ from the
 * target Task on purpose, so the sync has real transformations to do:
 * name -> title, details -> description, state -> status, due (MM/dd/yyyy) -> dueDate.
 * Everything is a String so a bad value is caught by our checks, not by JSON parsing.
 */
public class SourceTaskRecord {

    private String sourceId;
    private String name;
    private String details;
    private String state;
    private String due;

    public String getSourceId() { return sourceId; }
    public void setSourceId(String sourceId) { this.sourceId = sourceId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getDue() { return due; }
    public void setDue(String due) { this.due = due; }
}
