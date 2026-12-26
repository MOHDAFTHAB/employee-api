package com.example.employee;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@CrossOrigin(origins = {"https://al-masaa-production.up.railway.app", "http://localhost:4200"})
@RestController
@RequestMapping("/api")
public class EntryApi {
    private final EntryRepository entries;
    private final EmployeeRepository users;
    private final Alerts alerts;

    public EntryApi(EntryRepository entries, EmployeeRepository users, Alerts alerts) {
        this.entries = entries;
        this.users = users;
        this.alerts = alerts;
    }

    @GetMapping("/entries")
    public List<Entry> list(@RequestHeader("X-Token") String t, @RequestParam String kind) {
        staff(t);
        return entries.findByKind(kind);
    }

    @PostMapping("/entries")
    public Entry save(@RequestHeader("X-Token") String t, @RequestBody Entry in) {
        staff(t);
        return entries.save(in);
    }

    @DeleteMapping("/entries/{id}")
    public void delete(@RequestHeader("X-Token") String t, @PathVariable Long id) {
        staff(t);
        entries.deleteById(id);
    }

    @PostMapping("/test-mail")
    public void testMail(@RequestHeader("X-Token") String t) {
        staff(t);
        if (!alerts.send("Al Masaa test", "Email alerts are working."))
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Email failed. Check the Railway logs.");
    }

    private void staff(String t) {
        Employee u = users.findByToken(t).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in again"));
        if (!"ADMIN".equals(u.access) && !"ACCOUNTANT".equals(u.access))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not allowed");
    }
}
