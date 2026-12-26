package com.example.employee;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

@CrossOrigin(origins = {"https://al-masaa-production.up.railway.app", "http://localhost:4200"})
@RestController
@RequestMapping("/api")
public class Api {
    private static final ZoneId ZONE = ZoneId.of("Asia/Dubai");
    private static final int FULL_DAY = 9 * 60; // 8 hours work + 1 hour lunch
    private final EmployeeRepository users;
    private final AttendanceRepository days;
    private final ExpenseRepository expenses;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public Api(EmployeeRepository users, AttendanceRepository days, ExpenseRepository expenses,
               @Value("${ADMIN_PASSWORD:}") String adminPassword) {
        this.users = users;
        this.days = days;
        this.expenses = expenses;
        if (!adminPassword.isBlank() && users.findByUsername("admin").isEmpty()) {
            Employee a = new Employee();
            a.name = "Admin"; a.role = "Admin"; a.salary = "0"; a.username = "admin";
            a.access = "ADMIN"; a.password = encoder.encode(adminPassword);
            users.save(a);
        }
    }

    public record Login(String username, String password) {}
    public record Session(String token, Employee user) {}
    public record Times(Long employeeId, LocalDateTime checkIn, LocalDateTime checkOut) {}
    public record Row(Long employeeId, String name, LocalDate date, LocalDateTime checkIn,
                      LocalDateTime checkOut, Long minutes, String status) {}

    @PostMapping("/login")
    public Session login(@RequestBody Login in) {
        Employee u = users.findByUsername(in.username())
                .filter(x -> x.password != null && encoder.matches(in.password(), x.password))
                .orElseThrow(() -> fail(HttpStatus.UNAUTHORIZED, "Wrong username or password"));
        u.token = UUID.randomUUID().toString();
        users.save(u);
        return new Session(u.token, u);
    }

    @GetMapping("/employees")
    public List<Employee> list(@RequestHeader("X-Token") String t) {
        Employee me = me(t);
        return staff(me) ? users.findAll() : List.of(me);
    }

    @PostMapping("/employees")
    public Employee save(@RequestHeader("X-Token") String t, @RequestBody Employee in) {
        Employee me = requireStaff(t);
        Employee e = in.id == null ? new Employee() : find(in.id);
        if (!"ADMIN".equals(me.access) && ("ADMIN".equals(in.access) || "ADMIN".equals(e.access)))
            throw fail(HttpStatus.FORBIDDEN, "Only admin can manage admins");
        e.name = in.name; e.role = in.role; e.salary = in.salary;
        e.paidSalary = in.paidSalary; e.overTime = in.overTime;
        e.access = in.access == null ? "EMPLOYEE" : in.access;
        e.username = in.username == null || in.username.isBlank() ? null : in.username.trim();
        if (in.password != null && !in.password.isBlank()) {
            e.password = encoder.encode(in.password);
            e.token = null;
        }
        e.calculate();
        return users.save(e);
    }

    @DeleteMapping("/employees/{id}")
    public void delete(@RequestHeader("X-Token") String t, @PathVariable Long id) {
        Employee me = requireStaff(t);
        Employee e = find(id);
        if (me.id.equals(id) || "ADMIN".equals(e.access))
            throw fail(HttpStatus.FORBIDDEN, "This account cannot be deleted");
        // fails if the employee has attendance or expenses, so history is kept
        users.delete(e);
    }

    @PostMapping("/attendance/checkin")
    public void checkIn(@RequestHeader("X-Token") String t) {
        Employee me = me(t);
        LocalDateTime now = now();
        if (days.findByEmployeeIdAndWorkDate(me.id, now.toLocalDate()).isPresent())
            throw fail(HttpStatus.CONFLICT, "Already checked in today");
        Attendance a = new Attendance();
        a.employee = me; a.workDate = now.toLocalDate(); a.checkIn = now;
        days.save(a);
    }

    @PostMapping("/attendance/checkout")
    public void checkOut(@RequestHeader("X-Token") String t) {
        Employee me = me(t);
        Attendance a = days.findByEmployeeIdAndWorkDate(me.id, now().toLocalDate())
                .filter(x -> x.checkOut == null)
                .orElseThrow(() -> fail(HttpStatus.CONFLICT, "No open check-in today"));
        a.checkOut = now();
        days.save(a);
    }

    @PutMapping("/attendance") // admin or accountant sets times; this also approves them
    public void setTimes(@RequestHeader("X-Token") String t, @RequestBody Times in) {
        requireStaff(t);
        if (in.checkIn() == null || in.checkOut() == null || !in.checkOut().isAfter(in.checkIn()))
            throw fail(HttpStatus.BAD_REQUEST, "Check-out must be after check-in");
        LocalDate date = in.checkIn().toLocalDate();
        Attendance a = days.findByEmployeeIdAndWorkDate(in.employeeId(), date).orElseGet(Attendance::new);
        a.employee = find(in.employeeId()); a.workDate = date;
        a.checkIn = in.checkIn(); a.checkOut = in.checkOut(); a.approved = true;
        days.save(a);
    }

    @GetMapping("/attendance")
    public List<Row> report(@RequestHeader("X-Token") String t,
                            @RequestParam String from, @RequestParam String to) {
        Employee me = me(t);
        LocalDate today = now().toLocalDate(), start = LocalDate.parse(from), end = LocalDate.parse(to);
        if (end.isAfter(today)) end = today;
        if (start.isBefore(end.minusDays(61))) start = end.minusDays(61);
        List<Employee> people = staff(me)
                ? users.findAll().stream().filter(e -> !"ADMIN".equals(e.access)).toList() : List.of(me);
        List<Row> rows = new ArrayList<>();
        for (LocalDate d = end; !d.isBefore(start); d = d.minusDays(1)) {
            Map<Long, Attendance> found = new HashMap<>();
            days.findByWorkDate(d).forEach(a -> found.put(a.employee.id, a));
            for (Employee e : people) {
                Attendance a = found.get(e.id);
                Long min = a == null || a.checkOut == null ? null : ChronoUnit.MINUTES.between(a.checkIn, a.checkOut);
                String status = a == null ? "ABSENT"
                        : min == null ? (d.equals(today) ? "WORKING" : "NO CHECKOUT")
                        : Boolean.TRUE.equals(a.approved) ? "APPROVED"
                        : min > FULL_DAY ? "NEEDS APPROVAL" : min < FULL_DAY ? "SHORT" : "PRESENT";
                rows.add(new Row(e.id, e.name, d, a == null ? null : a.checkIn,
                        a == null ? null : a.checkOut, min, status));
            }
        }
        return rows;
    }

    @GetMapping("/expenses")
    public List<Expense> expenses(@RequestHeader("X-Token") String t,
                                  @RequestParam String from, @RequestParam String to) {
        Employee me = me(t);
        return expenses.findBySpentOnBetween(LocalDate.parse(from), LocalDate.parse(to)).stream()
                .filter(x -> staff(me) || x.employee.id.equals(me.id)).toList();
    }

    @PostMapping("/expenses")
    public void addExpense(@RequestHeader("X-Token") String t, @RequestBody Expense in) {
        Employee me = me(t);
        if (in.amount == null || in.amount.signum() <= 0 || in.spentOn == null)
            throw fail(HttpStatus.BAD_REQUEST, "Enter date and amount");
        in.id = null; in.employee = me;
        expenses.save(in);
    }

    private Employee me(String t) {
        return users.findByToken(t).orElseThrow(() -> fail(HttpStatus.UNAUTHORIZED, "Please sign in again"));
    }
    private Employee requireStaff(String t) {
        Employee me = me(t);
        if (!staff(me)) throw fail(HttpStatus.FORBIDDEN, "Not allowed");
        return me;
    }
    private Employee find(Long id) {
        return users.findById(id).orElseThrow(() -> fail(HttpStatus.NOT_FOUND, "Employee not found"));
    }
    private static boolean staff(Employee e) {
        return "ADMIN".equals(e.access) || "ACCOUNTANT".equals(e.access);
    }
    private static LocalDateTime now() {
        return LocalDateTime.now(ZONE).truncatedTo(ChronoUnit.MINUTES);
    }
    private static ResponseStatusException fail(HttpStatus s, String message) {
        return new ResponseStatusException(s, message);
    }
}
