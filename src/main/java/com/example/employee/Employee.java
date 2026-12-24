package com.example.employee;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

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
    public String getPending() { return calculatePending(); }
    public void setPending(String pending) { this.pending = pending; }
    public String getOverTime() { return overTime; }
    public void setOverTime(String overTime) { this.overTime = overTime; }

    @PrePersist
    @PreUpdate
    private void storePending() {
        pending = calculatePending();
    }

    private String calculatePending() {
        try {
            return toNumber(salary).subtract(toNumber(paidSalary)).toPlainString();
        } catch (NumberFormatException ex) {
            return ""; // salary or paid is not a number
        }
    }

    private static BigDecimal toNumber(String value) {
        if (value == null || value.isBlank()) return BigDecimal.ZERO;
        return new BigDecimal(value.replace(",", "").trim());
    }
}