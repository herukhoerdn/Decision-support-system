package org.spkaras.model;

public class Criteria {

    private int id;
    private String code;
    private String name;
    private String type;
    private double weight;
    private String dataSource;

    public Criteria(int id, String code, String name,
                    String type, double weight, String dataSource) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.type = type;
        this.weight = weight;
        this.dataSource = dataSource;
    }

    public int getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public double getWeight() {
        return weight;
    }

    public String getDataSource() {
        return dataSource;
    }
}
