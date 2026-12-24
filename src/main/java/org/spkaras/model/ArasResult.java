package org.spkaras.model;

public class ArasResult {

    private int employeeId;
    private String employeeCode;
    private String employeeName;
    private double si;
    private double ki;
    private int ranking;

    public ArasResult(
            int employeeId,
            String employeeCode,
            String employeeName,
            double si,
            double ki,
            int ranking
    ) {
        this.employeeId = employeeId;
        this.employeeCode = employeeCode;
        this.employeeName = employeeName;
        this.si = si;
        this.ki = ki;
        this.ranking = ranking;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public double getSi() {
        return si;
    }

    public double getKi() {
        return ki;
    }

    public int getRanking() {
        return ranking;
    }
}
