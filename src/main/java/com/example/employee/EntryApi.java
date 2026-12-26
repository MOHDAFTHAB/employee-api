package com.example.employee;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;

@CrossOrigin(origins = {"https://al-masaa-production.up.railway.app", "http://localhost:4200"})
@RestController
@RequestMapping("/api")
public class EntryApi {
    private final EntryRepository entries;
    private final EmployeeRepository users;
    private final Alerts alerts;
    private final AttendanceRepository days;

    public EntryApi(EntryRepository entries, EmployeeRepository users, Alerts alerts, AttendanceRepository days) {
        this.days = days;
        this.entries = entries;
        this.users = users;
        this.alerts = alerts;
    }

    @GetMapping("/entries")
    public List<Entry> list(@RequestHeader("X-Token") String t, @RequestParam String kind) {
        Employee u = staff(t);
        if ("EMAIL".equals(kind)) admin(u);
        return entries.findByKind(kind);
    }

    @PostMapping("/entries")
    public Entry save(@RequestHeader("X-Token") String t, @RequestBody Entry in) {
        Employee u = staff(t);
        if ("EMAIL".equals(in.kind) || (in.id != null && entries.findById(in.id).map(x -> "EMAIL".equals(x.kind)).orElse(false))) admin(u);
        return entries.save(in);
    }

    @DeleteMapping("/entries/{id}")
    public void delete(@RequestHeader("X-Token") String t, @PathVariable Long id) {
        Employee u = staff(t);
        if (entries.findById(id).map(x -> "EMAIL".equals(x.kind)).orElse(false)) admin(u);
        entries.deleteById(id);
    }

    @PostMapping("/test-mail")
    public void testMail(@RequestHeader("X-Token") String t) {
        staff(t);
        String error = alerts.send("Al Masaa test", "Email alerts are working.");
        if (error != null) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, error);
    }

    @GetMapping("/notifications")
    public List<String> notifications(@RequestHeader("X-Token") String t) {
        staff(t);
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Dubai"));
        List<String> lines = new ArrayList<>();
        for (Attendance a : days.findByWorkDate(today)) {
            lines.add(a.employee.name + " checked in at " + a.checkIn.toLocalTime());
            if (a.checkOut != null) lines.add(a.employee.name + " checked out at " + a.checkOut.toLocalTime());
        }
        lines.addAll(alerts.due(today, false));
        return lines;
    }

    private void admin(Employee u) {
        if (!"ADMIN".equals(u.access)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin only");
    }

    private Employee staff(String t) {
        Employee u = users.findByToken(t).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in again"));
        if (!"ADMIN".equals(u.access) && !"ACCOUNTANT".equals(u.access))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not allowed");
        return u;
    }
}
