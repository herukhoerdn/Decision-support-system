package org.spkaras.model;

public class AssessmentPeriod {

    private int id;
    private String periodName;
    private int workingDays;

    public AssessmentPeriod(
            int id,
            String periodName,
            int workingDays
    ) {
        this.id = id;
        this.periodName = periodName;
        this.workingDays = workingDays;
    }

    public int getId() {
        return id;
    }

    public String getPeriodName() {
        return periodName;
    }

    public int getWorkingDays() {
        return workingDays;
    }
}
