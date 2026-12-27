package org.spkaras.model;

import java.time.LocalDate;

public class DailyAttendance {
    private int id;
    private int employeeId;
    private int periodId;
    private LocalDate attendanceDate;
    private String attendanceStatus;

    public DailyAttendance(int id, int employeeId, int periodId,
                           LocalDate attendanceDate, String attendanceStatus) {
        this.id = id;
        this.employeeId = employeeId;
        this.periodId = periodId;
        this.attendanceDate = attendanceDate;
        this.attendanceStatus = attendanceStatus;
    }

    public DailyAttendance(int employeeId, int periodId,
                           LocalDate attendanceDate, String attendanceStatus) {
        this(0, employeeId, periodId, attendanceDate, attendanceStatus);
    }

    public int getId() { return id; }
    public int getEmployeeId() { return employeeId; }
    public int getPeriodId() { return periodId; }
    public LocalDate getAttendanceDate() { return attendanceDate; }
    public String getAttendanceStatus() { return attendanceStatus; }

    public void setId(int id) { this.id = id; }
    public void setEmployeeId(int employeeId) { this.employeeId = employeeId; }
    public void setPeriodId(int periodId) { this.periodId = periodId; }
    public void setAttendanceDate(LocalDate attendanceDate) {
        this.attendanceDate = attendanceDate;
    }
    public void setAttendanceStatus(String attendanceStatus) {
        this.attendanceStatus = attendanceStatus;
    }
}

