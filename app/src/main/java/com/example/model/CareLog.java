package com.example.model;

/**
 * Represents a care event (Watered, Misted, Fertilized, Repotted) stored in SQLite.
 */
public class CareLog {
    private long id;
    private long plantId;
    private String plantName;
    private String actionType;
    private String note;
    private String timestamp;

    public CareLog(long id, long plantId, String plantName, String actionType, String note, String timestamp) {
        this.id = id;
        this.plantId = plantId;
        this.plantName = plantName;
        this.actionType = actionType;
        this.note = note;
        this.timestamp = timestamp;
    }

    public long getId() {
        return id;
    }

    public long getPlantId() {
        return plantId;
    }

    public String getPlantName() {
        return plantName;
    }

    public void setPlantName(String plantName) {
        this.plantName = plantName;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getTimestamp() {
        return timestamp;
    }
}
