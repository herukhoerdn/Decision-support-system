package org.spkaras.model;

public class AttendanceRecord {

    private int id;
    private int employeeId;
    private int periodId;
    private int presentDays;
    private int sickDays;
    private int permissionDays;
    private int absentDays;
    private int lateCount;

    public AttendanceRecord(
            int id,
            int employeeId,
            int periodId,
            int presentDays,
            int sickDays,
            int permissionDays,
            int absentDays,
            int lateCount
    ) {
        this.id = id;
        this.employeeId = employeeId;
        this.periodId = periodId;
        this.presentDays = presentDays;
        this.sickDays = sickDays;
        this.permissionDays = permissionDays;
        this.absentDays = absentDays;
        this.lateCount = lateCount;
    }

    public int getId() {
        return id;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public int getPeriodId() {
        return periodId;
    }

    public int getPresentDays() {
        return presentDays;
    }

    public int getSickDays() {
        return sickDays;
    }

    public int getPermissionDays() {
        return permissionDays;
    }

    public int getAbsentDays() {
        return absentDays;
    }

    public int getLateCount() {
        return lateCount;
    }
}
