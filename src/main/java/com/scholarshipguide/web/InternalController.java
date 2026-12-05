package com.scholarshipguide.web;

import com.scholarshipguide.service.ReminderService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InternalController {

    private final ReminderService reminders;
    private final String token;

    public InternalController(ReminderService reminders, @Value("${app.reminders.token:}") String token) {
        this.reminders = reminders;
        this.token = token.trim();
    }

    @PostMapping("/internal/reminders/run")
    public ResponseEntity<String> run(@RequestHeader(value = "X-Reminder-Token", required = false) String sent) {
        if (token.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Not found");
        }
        if (sent == null || !MessageDigest.isEqual(
                sent.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Forbidden");
        }
        return ResponseEntity.ok("sent=" + reminders.sendDue());
    }
}
