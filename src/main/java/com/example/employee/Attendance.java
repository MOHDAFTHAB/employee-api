package com.example.employee;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name = "attendance", uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "work_date"}))
public class Attendance {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "employee_id")
    public Employee employee;
    @Column(name = "work_date", nullable = false)
    public LocalDate workDate;
    public LocalDateTime checkIn, checkOut;
    public Boolean approved;
}
