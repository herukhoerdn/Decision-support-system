package org.spkaras.model;

public class Subcriteria {

    private int id;
    private int criteriaId;
    private String label;
    private Double minValue;
    private Double maxValue;
    private double numericValue;

    public Subcriteria(
            int id,
            int criteriaId,
            String label,
            Double minValue,
            Double maxValue,
            double numericValue
    ) {
        this.id = id;
        this.criteriaId = criteriaId;
        this.label = label;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.numericValue = numericValue;
    }

    public int getId() {
        return id;
    }

    public int getCriteriaId() {
        return criteriaId;
    }

    public String getLabel() {
        return label;
    }

    public Double getMinValue() {
        return minValue;
    }

    public Double getMaxValue() {
        return maxValue;
    }

    public double getNumericValue() {
        return numericValue;
    }
}
