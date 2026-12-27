package org.spkaras.model;

public class TechnicalSkillAssessment {

    private int id;
    private int employeeId;
    private int periodId;
    private String aspectCode;
    private String predicate;
    private double numericValue;

    public TechnicalSkillAssessment(
            int id,
            int employeeId,
            int periodId,
            String aspectCode,
            String predicate,
            double numericValue
    ) {
        this.id = id;
        this.employeeId = employeeId;
        this.periodId = periodId;
        this.aspectCode = aspectCode;
        this.predicate = predicate;
        this.numericValue = numericValue;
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

    public String getAspectCode() {
        return aspectCode;
    }

    public String getPredicate() {
        return predicate;
    }

    public double getNumericValue() {
        return numericValue;
    }
}
