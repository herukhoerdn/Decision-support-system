package org.spkaras.model;

public class PerformanceAssessment {

    private int id;
    private int employeeId;
    private int periodId;
    private int criteriaId;
    private String predicate;
    private double numericValue;

    public PerformanceAssessment(
            int id,
            int employeeId,
            int periodId,
            int criteriaId,
            String predicate,
            double numericValue
    ) {
        this.id = id;
        this.employeeId = employeeId;
        this.periodId = periodId;
        this.criteriaId = criteriaId;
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

    public int getCriteriaId() {
        return criteriaId;
    }

    public String getPredicate() {
        return predicate;
    }

    public double getNumericValue() {
        return numericValue;
    }
}
