package com.example.employee;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

@Entity
@Table(name = "employees")
public class Employee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String name;
    @NotBlank
    private String role;
    @NotBlank
    private String salary;
    private String paidSalary;
    private String pending;
    private String overTime;

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getSalary() { return salary; }
    public void setSalary(String salary) { this.salary = salary; }
    public String getPaidSalary() { return paidSalary; }
    public void setPaidSalary(String paidSalary) { this.paidSalary = paidSalary; }
    public String getPending() { return pending; }
    public void setPending(String pending) { this.pending = pending; }
    public String getOverTime() { return overTime; }
    public void setOverTime(String overTime) { this.overTime = overTime; }
}
