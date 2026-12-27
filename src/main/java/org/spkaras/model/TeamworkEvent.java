package org.spkaras.model;

import java.time.LocalDate;

public class TeamworkEvent {
    private int id;
    private int periodId;
    private String eventCode;
    private String eventName;
    private LocalDate eventDate;

    public TeamworkEvent(int id, int periodId, String eventCode,
                         String eventName, LocalDate eventDate) {
        this.id = id;
        this.periodId = periodId;
        this.eventCode = eventCode;
        this.eventName = eventName;
        this.eventDate = eventDate;
    }

    public TeamworkEvent(int periodId, String eventCode,
                         String eventName, LocalDate eventDate) {
        this(0, periodId, eventCode, eventName, eventDate);
    }

    public int getId() { return id; }
    public int getPeriodId() { return periodId; }
    public String getEventCode() { return eventCode; }
    public String getEventName() { return eventName; }
    public LocalDate getEventDate() { return eventDate; }

    public void setId(int id) { this.id = id; }
    public void setPeriodId(int periodId) { this.periodId = periodId; }
    public void setEventCode(String eventCode) { this.eventCode = eventCode; }
    public void setEventName(String eventName) { this.eventName = eventName; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
}
