package org.spkaras.model;

public class TeamworkAttendance {
    private int id;
    private int employeeId;
    private int eventId;
    private String attendanceStatus;

    public TeamworkAttendance(int id, int employeeId,
                              int eventId, String attendanceStatus) {
        this.id = id;
        this.employeeId = employeeId;
        this.eventId = eventId;
        this.attendanceStatus = attendanceStatus;
    }

    public TeamworkAttendance(int employeeId,
                              int eventId, String attendanceStatus) {
        this(0, employeeId, eventId, attendanceStatus);
    }

    public int getId() { return id; }
    public int getEmployeeId() { return employeeId; }
    public int getEventId() { return eventId; }
    public String getAttendanceStatus() { return attendanceStatus; }

    public void setId(int id) { this.id = id; }
    public void setEmployeeId(int employeeId) { this.employeeId = employeeId; }
    public void setEventId(int eventId) { this.eventId = eventId; }
    public void setAttendanceStatus(String attendanceStatus) {
        this.attendanceStatus = attendanceStatus;
    }
}
