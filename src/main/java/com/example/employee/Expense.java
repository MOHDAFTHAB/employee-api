package com.example.employee;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class Expense {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @ManyToOne @JoinColumn(name = "employee_id")
    public Employee employee;
    public LocalDate spentOn;
    public String note;
    public BigDecimal amount;
}
