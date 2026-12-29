package com.example.employee;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Component
@EnableScheduling
public class Alerts {
    private final EntryRepository entries;
    private final AttendanceRepository days;
    @Value("${BREVO_API_KEY:}") private String key;
    @Value("${MAIL_FROM:sidheequekpsnew@gmail.com}") private String from;
    @Value("${ALERT_EMAIL:sidheequekpsnew@gmail.com}") private String to;

    public Alerts(EntryRepository entries, AttendanceRepository days) {
        this.entries = entries;
        this.days = days;
    }

    @Scheduled(cron = "0 0 8 * * *", zone = "Asia/Dubai")
    public void daily() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Dubai"));
        List<String> lines = due(today, true);
        for (Attendance a : days.findByWorkDate(today.minusDays(1))) {
            if (a.checkOut == null) lines.add(a.employee.name + " did not check out yesterday");
            else if (!Boolean.TRUE.equals(a.approved) && Duration.between(a.checkIn, a.checkOut).toMinutes() != 540)
                lines.add(a.employee.name + " worked " + hours(Duration.between(a.checkIn, a.checkOut).toMinutes()) + " h yesterday (standard 9 with lunch)");
        }
        if (!lines.isEmpty()) send("Al Masaa alerts " + today, String.join("\n", lines));
    }

    public List<String> due(LocalDate today, boolean scheduled) {
        DayOfWeek day = today.getDayOfWeek();
        List<String> lines = new ArrayList<>();
        for (Entry c : entries.findByKind("CHEQUE"))
            if ("Pending".equals(c.status) && c.dueDate != null && !c.dueDate.isAfter(today.plusDays(7)))
                lines.add("Cheque " + c.chequeNo + " (" + c.name + ") AED " + c.total + " due " + c.dueDate);
        for (Entry s : entries.findByKind("SITE")) {
            if (s.dueDate == null || "Completed".equals(s.status)) continue;
            long left = ChronoUnit.DAYS.between(today, s.dueDate);
            boolean soon = left <= 30 && Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY).contains(day);
            boolean later = left > 30 && left <= 60 && (day == DayOfWeek.MONDAY || day == DayOfWeek.THURSDAY);
            if (scheduled ? soon || later : left <= 60)
                lines.add("Site " + s.name + " due " + s.dueDate + (left < 0 ? " (OVERDUE)" : " (" + left + " days left)"));
        }
        return lines;
    }

    @Scheduled(cron = "0 30 8 * * MON", zone = "Asia/Dubai")
    public void weekly() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Dubai")), start = today.minusDays(7);
        Map<String, Long> worked = new TreeMap<>();
        for (LocalDate d = start; d.isBefore(today); d = d.plusDays(1))
            for (Attendance a : days.findByWorkDate(d)) {
                if (a.checkOut == null) continue;
                long m = Duration.between(a.checkIn, a.checkOut).toMinutes();
                worked.merge(a.employee.name, m > 300 ? m - 60 : m, Long::sum);
            }
        StringBuilder text = new StringBuilder("Week from " + start + " to " + today.minusDays(1) + "\n\nHOURS\n");
        worked.forEach((n, m) -> text.append(n).append(": ").append(hours(m)).append(" h\n"));
        for (String kind : List.of("CREDIT", "DEBIT")) {
            text.append('\n').append(kind).append("S\n");
            BigDecimal sum = BigDecimal.ZERO;
            for (Entry e : entries.findByKind(kind)) {
                if (e.date == null || e.date.isBefore(start) || !e.date.isBefore(today)) continue;
                BigDecimal total = e.total == null ? BigDecimal.ZERO : e.total;
                sum = sum.add(total);
                text.append(e.date).append("  ").append(e.name).append("  total AED ").append(total)
                        .append(kind.equals("CREDIT") ? "  received AED " : "  paid AED ").append(e.paid == null ? 0 : e.paid).append('\n');
            }
            text.append("Total AED ").append(sum).append('\n');
        }
        send("Al Masaa weekly report", text.toString());
    }

    /** Returns null when sent, otherwise the reason it failed. */
    public String send(String subject, String text) {
        if (key.isBlank()) return "Key not set. Service: " + System.getenv("RAILWAY_SERVICE_NAME")
                + ", domain: " + System.getenv("RAILWAY_PUBLIC_DOMAIN")
                + ", mail variables: " + System.getenv().keySet().stream()
                .filter(k -> k.contains("BREVO") || k.contains("MAIL")).toList();
        List<Map<String, String>> people = new ArrayList<>(entries.findByKind("EMAIL").stream()
                .filter(e -> e.name != null && e.name.contains("@"))
                .map(e -> Map.of("email", e.name.trim())).toList());
        if (people.isEmpty()) people.add(Map.of("email", to));
        try {
            RestClient.create().post().uri("https://api.brevo.com/v3/smtp/email")
                    .header("api-key", key.trim()).contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("sender", Map.of("email", from, "name", "Al Masaa"),
                            "to", people, "subject", subject, "textContent", text))
                    .retrieve().toBodilessEntity();
            return null;
        } catch (RestClientResponseException e) {
            System.err.println("Email failed: " + e.getResponseBodyAsString());
            return "Brevo: " + e.getResponseBodyAsString();
        } catch (Exception e) {
            System.err.println("Email failed: " + e.getMessage());
            return e.getMessage();
        }
    }

    private static String hours(long minutes) {
        return String.format("%.2f", minutes / 60.0);
    }
}
