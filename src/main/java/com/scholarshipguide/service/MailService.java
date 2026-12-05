package com.scholarshipguide.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final ObjectProvider<JavaMailSender> senderProvider;
    private final ObjectMapper json;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final boolean enabled;
    private final String from;
    private final String fromName;
    private final String brevoKey;
    private final String brevoUrl;

    public MailService(ObjectProvider<JavaMailSender> senderProvider, ObjectMapper json,
                       @Value("${app.mail.enabled:false}") boolean enabled,
                       @Value("${app.mail.from:}") String from,
                       @Value("${app.mail.from-name:Scholarship Guide}") String fromName,
                       @Value("${app.mail.brevo-key:}") String brevoKey,
                       @Value("${app.mail.brevo-url:https://api.brevo.com/v3/smtp/email}") String brevoUrl) {
        this.senderProvider = senderProvider;
        this.json = json;
        this.enabled = enabled;
        this.from = from.trim();
        this.fromName = fromName;
        this.brevoKey = brevoKey.trim();
        this.brevoUrl = brevoUrl.trim();
    }

    public void sendOtp(String to, String code, int minutes) {
        deliver(to, "Your scholarship guide login code",
                "Your one-time code is " + code + ". It is valid for " + minutes + " minutes.\n\n"
                        + "If you did not request this, you can ignore this email.",
                "OTP for " + to + " is " + code);
    }

    public void sendReminder(String to, String scholarship, LocalDate lastDate, long daysLeft) {
        String when = daysLeft <= 0 ? "today" : daysLeft == 1 ? "tomorrow" : "in " + daysLeft + " days";
        String text = "The last date for " + scholarship + " is " + lastDate.format(DATE)
                + " (" + when + ").\n\nPlease apply before it ends.";
        deliver(to, "Reminder: " + scholarship + " closes " + when, text,
                "Reminder for " + to + ": " + scholarship + " closes " + when);
    }

    public void sendStatus(String to, String scholarship, boolean approved, String reason) {
        String text = approved
                ? "Good news. Your application for " + scholarship + " got approved."
                : "Your application for " + scholarship + " was rejected.\n\nReason: " + reason
                        + "\n\nPlease log in, fix this and resubmit your application.";
        deliver(to, "Your application for " + scholarship + (approved ? " got approved" : " was rejected"), text,
                "Status mail for " + to + ": " + scholarship + (approved ? " approved" : " rejected. Reason: " + reason));
    }

    private void deliver(String to, String subject, String text, String consoleLine) {
        if (!enabled) {
            log.info("Mail disabled. {}", consoleLine);
            return;
        }
        if (!brevoKey.isEmpty()) {
            sendWithBrevo(to, subject, text);
            return;
        }
        JavaMailSender sender = senderProvider.getIfAvailable();
        if (sender == null) {
            log.info("Mail not configured. {}", consoleLine);
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        if (!from.isBlank()) {
            message.setFrom(from);
        }
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        sender.send(message);
    }

    private void sendWithBrevo(String to, String subject, String text) {
        if (from.isEmpty()) {
            throw new IllegalStateException("MAIL_FROM is not set");
        }
        try {
            String body = json.writeValueAsString(Map.of(
                    "sender", Map.of("email", from, "name", fromName),
                    "to", List.of(Map.of("email", to)),
                    "subject", subject,
                    "textContent", text));
            HttpRequest request = HttpRequest.newBuilder(URI.create(brevoUrl))
                    .timeout(Duration.ofSeconds(20))
                    .header("api-key", brevoKey)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                String detail = response.body() == null ? "" : response.body();
                throw new IllegalStateException("Email service replied " + response.statusCode() + ": "
                        + detail.substring(0, Math.min(200, detail.length())));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not reach the email service", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Email sending was interrupted", e);
        }
    }
}
