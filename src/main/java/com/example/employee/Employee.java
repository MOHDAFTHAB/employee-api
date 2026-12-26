package com.example.employee;

import com.fasterxml.jackson.annotation.*;
import jakarta.persistence.*;

@Entity
@Table(name = "employees")
public class Employee {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String name, role, salary, paidSalary, pending, overTime; // overTime = allowance/overtime
    @Column(unique = true)
    public String username;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public String password;
    public String access; // ADMIN, ACCOUNTANT, EMPLOYEE
    @JsonIgnore
    public String token;

    @PostLoad @PrePersist @PreUpdate
    void calculate() {
        try {
            pending = num(salary).add(num(overTime)).subtract(num(paidSalary)).toPlainString();
        } catch (NumberFormatException e) {
            pending = "";
        }
    }

    private static java.math.BigDecimal num(String v) {
        return v == null || v.isBlank() ? java.math.BigDecimal.ZERO
                : new java.math.BigDecimal(v.replace(",", "").trim());
    }
}
