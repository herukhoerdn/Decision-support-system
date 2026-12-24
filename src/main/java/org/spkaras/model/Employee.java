package org.spkaras.model;

public class Employee {

    private int id;
    private String code;
    private String initials;
    private String position;
    private String employmentStatus;

    public Employee(int id, String code, String initials,
                    String position, String employmentStatus) {
        this.id = id;
        this.code = code;
        this.initials = initials;
        this.position = position;
        this.employmentStatus = employmentStatus;
    }

    public int getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getInitials() {
        return initials;
    }

    public String getPosition() {
        return position;
    }

    public String getEmploymentStatus() {
        return employmentStatus;
    }
}
