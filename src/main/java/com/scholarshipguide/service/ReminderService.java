package com.scholarshipguide.service;

import com.scholarshipguide.model.ReminderLog;
import com.scholarshipguide.model.ReminderSubscription;
import com.scholarshipguide.model.Scholarship;
import com.scholarshipguide.repo.ApplicationRepository;
import com.scholarshipguide.repo.ReminderLogRepository;
import com.scholarshipguide.repo.ReminderSubscriptionRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class ReminderService {

    private static final Logger log = LoggerFactory.getLogger(ReminderService.class);
    private static final int[] THRESHOLDS = {1, 3, 7};

    private final ReminderSubscriptionRepository subscriptions;
    private final ReminderLogRepository logs;
    private final ApplicationRepository applications;
    private final MailService mail;

    public ReminderService(ReminderSubscriptionRepository subscriptions, ReminderLogRepository logs,
                           ApplicationRepository applications, MailService mail) {
        this.subscriptions = subscriptions;
        this.logs = logs;
        this.applications = applications;
        this.mail = mail;
    }

    @Scheduled(cron = "${app.reminders.cron:0 0 9 * * *}")
    public void scheduledRun() {
        try {
            log.info("Scheduled reminder run sent {} email(s)", sendDue());
        } catch (Exception e) {
            log.error("Scheduled reminder run failed", e);
        }
    }

    public int sendDue() {
        LocalDate today = LocalDate.now();
        int sent = 0;
        for (ReminderSubscription sub : subscriptions.findAll()) {
            Scholarship s = sub.getScholarship();
            if (!s.isActive() || s.getLastDate() == null) {
                continue;
            }
            long daysLeft = ChronoUnit.DAYS.between(today, s.getLastDate());
            if (daysLeft < 0 || daysLeft > THRESHOLDS[THRESHOLDS.length - 1]) {
                continue;
            }
            if (applications.existsByUserEmailAndScholarshipId(sub.getUserEmail(), s.getId())) {
                continue;
            }
            int bucket = bucketFor(daysLeft);
            if (logs.existsByUserEmailAndScholarshipIdAndThreshold(sub.getUserEmail(), s.getId(), bucket)) {
                continue;
            }
            try {
                mail.sendReminder(sub.getUserEmail(), s.getName(), s.getId(), s.getLastDate(), daysLeft);
                logs.save(new ReminderLog(sub.getUserEmail(), s.getId(), bucket));
                sent++;
            } catch (Exception e) {
                log.warn("Could not send reminder to {} for {}: {}", sub.getUserEmail(), s.getName(), e.getMessage());
            }
        }
        return sent;
    }

    static int bucketFor(long daysLeft) {
        for (int threshold : THRESHOLDS) {
            if (daysLeft <= threshold) {
                return threshold;
            }
        }
        return -1;
    }
}
