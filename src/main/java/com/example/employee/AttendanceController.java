package com.example.employee;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class AttendanceController {
    private final EmployeeRepository employees;
    private final AttendanceRepository attendance;
    private final ZoneId zone;

    public AttendanceController(EmployeeRepository employees, AttendanceRepository attendance,
                                @Value("${app.timezone}") String timezone) {
        this.employees = employees;
        this.attendance = attendance;
        this.zone = ZoneId.of(timezone);
    }

    public record DailyReport(Long employeeId, String name, String role,
                              LocalDateTime checkIn, LocalDateTime checkOut,
                              Long workedMinutes, String status) {}

    @PostMapping("/attendance/{employeeId}/checkin")
    @ResponseStatus(HttpStatus.CREATED)
    public Attendance checkIn(@PathVariable Long employeeId) {
        Employee employee = employees.findById(employeeId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
        LocalDateTime now = now();
        if (attendance.findByEmployeeIdAndWorkDate(employeeId, now.toLocalDate()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already checked in today");
        }
        return attendance.save(new Attendance(employee, now));
    }

    @PostMapping("/attendance/{employeeId}/checkout")
    public Attendance checkOut(@PathVariable Long employeeId) {
        LocalDateTime now = now();
        Attendance record = attendance.findByEmployeeIdAndWorkDate(employeeId, now.toLocalDate())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Not checked in today"));
        if (record.getCheckOut() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already checked out today");
        }
        record.setCheckOut(now);
        return attendance.save(record);
    }

    @GetMapping("/reports/daily")
    public List<DailyReport> daily(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate day = date != null ? date : now().toLocalDate();
        Map<Long, Attendance> byEmployee = attendance.findByWorkDate(day).stream()
                .collect(Collectors.toMap(a -> a.getEmployee().getId(), Function.identity()));
        return employees.findAll().stream()
                .map(e -> toReport(e, byEmployee.get(e.getId())))
                .toList();
    }

    private DailyReport toReport(Employee e, Attendance a) {
        if (a == null) {
            return new DailyReport(e.getId(), e.getName(), e.getRole(), null, null, null, "ABSENT");
        }
        boolean done = a.getCheckOut() != null;
        Long minutes = done ? ChronoUnit.MINUTES.between(a.getCheckIn(), a.getCheckOut()) : null;
        return new DailyReport(e.getId(), e.getName(), e.getRole(), a.getCheckIn(), a.getCheckOut(),
                minutes, done ? "COMPLETED" : "CHECKED_IN");
    }

    private LocalDateTime now() {
        return LocalDateTime.now(zone).truncatedTo(ChronoUnit.SECONDS);
    }
}
