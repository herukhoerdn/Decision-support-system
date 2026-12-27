package org.spkaras.model;

public class CalculationDetail {

    private final int id;
    private final int runId;
    private final String alternativeCode;
    private final String criteriaCode;
    private final double rawValue;
    private final double transformedValue;
    private final double normalizedValue;
    private final double weightedValue;

    public CalculationDetail(
            int id,
            int runId,
            String alternativeCode,
            String criteriaCode,
            double rawValue,
            double transformedValue,
            double normalizedValue,
            double weightedValue
    ) {
        this.id = id;
        this.runId = runId;
        this.alternativeCode = alternativeCode;
        this.criteriaCode = criteriaCode;
        this.rawValue = rawValue;
        this.transformedValue = transformedValue;
        this.normalizedValue = normalizedValue;
        this.weightedValue = weightedValue;
    }

    public int getId() {
        return id;
    }

    public int getRunId() {
        return runId;
    }

    public String getAlternativeCode() {
        return alternativeCode;
    }

    public String getCriteriaCode() {
        return criteriaCode;
    }

    public double getRawValue() {
        return rawValue;
    }

    public double getTransformedValue() {
        return transformedValue;
    }

    public double getNormalizedValue() {
        return normalizedValue;
    }

    public double getWeightedValue() {
        return weightedValue;
    }
}
