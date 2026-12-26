package com.example.employee;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "entries")
public class Entry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String kind; // DEBIT, CREDIT, CHEQUE, SITE
    public String name, party, site, location, category, status, chequeNo;
    public BigDecimal total, paid;
    public LocalDate date, dueDate;
}
