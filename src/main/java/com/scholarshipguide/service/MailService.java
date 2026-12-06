package com.scholarshipguide.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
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
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final ObjectProvider<JavaMailSender> senderProvider;
    private final ObjectMapper json;
    private final MailTemplates templates;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final boolean enabled;
    private final String from;
    private final String fromName;
    private final String brevoKey;
    private final String brevoUrl;

    public MailService(ObjectProvider<JavaMailSender> senderProvider, ObjectMapper json, MailTemplates templates,
                       @Value("${app.mail.enabled:false}") boolean enabled,
                       @Value("${app.mail.from:}") String from,
                       @Value("${app.mail.from-name:Scholarship Guide}") String fromName,
                       @Value("${app.mail.brevo-key:}") String brevoKey,
                       @Value("${app.mail.brevo-url:https://api.brevo.com/v3/smtp/email}") String brevoUrl) {
        this.senderProvider = senderProvider;
        this.json = json;
        this.templates = templates;
        this.enabled = enabled;
        this.from = from.trim();
        this.fromName = fromName;
        this.brevoKey = brevoKey.trim();
        this.brevoUrl = brevoUrl.trim();
    }

    public void sendOtp(String to, String code, int minutes) {
        String html = templates.render("otp", Map.of("code", code, "minutes", minutes));
        deliver(to, "Your scholarship guide login code",
                "Your one-time code is " + code + ". It is valid for " + minutes + " minutes.\n\n"
                        + "If you did not request this, you can ignore this email.",
                html, "OTP for " + to + " is " + code);
    }

    public void sendReminder(String to, String scholarship, Long scholarshipId, LocalDate lastDate, long daysLeft) {
        String when = daysLeft <= 0 ? "today" : daysLeft == 1 ? "tomorrow" : "in " + daysLeft + " days";
        String badge = daysLeft <= 0 ? "Last day is today" : daysLeft == 1 ? "1 day left" : daysLeft + " days left";
        String link = templates.siteUrl() + "/scholarships/" + scholarshipId;
        String text = "The last date for " + scholarship + " is " + lastDate.format(DATE)
                + " (" + when + ").\n\nPlease apply before it ends.\n\n" + link;
        String html = templates.render("reminder", Map.of("scholarship", scholarship,
                "lastDate", lastDate.format(DATE), "badge", badge, "link", link));
        deliver(to, "Reminder: " + scholarship + " closes " + when, text, html,
                "Reminder for " + to + ": " + scholarship + " closes " + when);
    }

    public void sendStatus(String to, String scholarship, Long scholarshipId, boolean approved, String reason) {
        String text;
        String html;
        if (approved) {
            String link = templates.siteUrl() + "/my-applications";
            text = "Good news. Your application for " + scholarship + " got approved.\n\n" + link;
            html = templates.render("approved", Map.of("scholarship", scholarship, "link", link));
        } else {
            String link = templates.siteUrl() + "/scholarships/" + scholarshipId;
            text = "Your application for " + scholarship + " was rejected.\n\nReason: " + reason
                    + "\n\nPlease log in, fix this and resubmit your application.\n\n" + link;
            html = templates.render("rejected", Map.of("scholarship", scholarship, "reason", reason, "link", link));
        }
        deliver(to, "Your application for " + scholarship + (approved ? " got approved" : " was rejected"), text, html,
                "Status mail for " + to + ": " + scholarship + (approved ? " approved" : " rejected. Reason: " + reason));
    }

    private void deliver(String to, String subject, String text, String html, String consoleLine) {
        if (!enabled) {
            log.info("Mail disabled. {}", consoleLine);
            return;
        }
        if (!brevoKey.isEmpty()) {
            sendWithBrevo(to, subject, text, html);
            return;
        }
        JavaMailSender sender = senderProvider.getIfAvailable();
        if (sender == null) {
            log.info("Mail not configured. {}", consoleLine);
            return;
        }
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            if (!from.isBlank()) {
                helper.setFrom(from);
            }
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(text, html);
            sender.send(message);
        } catch (MessagingException e) {
            throw new IllegalStateException("Could not build the email", e);
        }
    }

    private void sendWithBrevo(String to, String subject, String text, String html) {
        if (from.isEmpty()) {
            throw new IllegalStateException("MAIL_FROM is not set");
        }
        try {
            String body = json.writeValueAsString(Map.of(
                    "sender", Map.of("email", from, "name", fromName),
                    "to", List.of(Map.of("email", to)),
                    "subject", subject,
                    "htmlContent", html,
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
