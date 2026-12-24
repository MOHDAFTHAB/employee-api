package com.example.employee;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import org.springframework.web.bind.annotation.CrossOrigin;
@CrossOrigin(origins = {
        "https://al-masaa-production.up.railway.app",
        "http://localhost:4200"
})
@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
    private final EmployeeRepository employees;

    public EmployeeController(EmployeeRepository employees) {
        this.employees = employees;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Employee create(@Valid @RequestBody Employee employee) {
        return employees.save(employee);
    }

    @GetMapping
    public List<Employee> all() {
        return employees.findAll();
    }

    @GetMapping("/{id}")
    public Employee one(@PathVariable Long id) {
        return find(id);
    }

    @PutMapping("/{id}")
    public Employee update(@PathVariable Long id, @Valid @RequestBody Employee data) {
        Employee e = find(id);
        e.setName(data.getName());
        e.setRole(data.getRole());
        e.setSalary(data.getSalary());
        e.setPaidSalary(data.getPaidSalary());
        e.setPending(data.getPending());
        e.setOverTime(data.getOverTime());
        return employees.save(e);
    }

    private Employee find(Long id) {
        return employees.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
    }
}