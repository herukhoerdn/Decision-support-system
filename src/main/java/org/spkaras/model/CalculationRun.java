package org.spkaras.model;

public class CalculationRun {

    private final int id;
    private final int periodId;
    private final String periodName;
    private final double totalWeight;
    private final String calculatedAt;

    public CalculationRun(
            int id,
            int periodId,
            String periodName,
            double totalWeight,
            String calculatedAt
    ) {
        this.id = id;
        this.periodId = periodId;
        this.periodName = periodName;
        this.totalWeight = totalWeight;
        this.calculatedAt = calculatedAt;
    }

    public int getId() {
        return id;
    }

    public int getPeriodId() {
        return periodId;
    }

    public String getPeriodName() {
        return periodName;
    }

    public double getTotalWeight() {
        return totalWeight;
    }

    public String getCalculatedAt() {
        return calculatedAt;
    }
}
