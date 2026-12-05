package com.scholarshipguide.web;

import com.scholarshipguide.model.ReminderSubscription;
import com.scholarshipguide.model.Scholarship;
import com.scholarshipguide.repo.ReminderSubscriptionRepository;
import com.scholarshipguide.repo.ScholarshipRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ReminderController {

    private final ReminderSubscriptionRepository subscriptions;
    private final ScholarshipRepository scholarships;

    public ReminderController(ReminderSubscriptionRepository subscriptions, ScholarshipRepository scholarships) {
        this.subscriptions = subscriptions;
        this.scholarships = scholarships;
    }

    @GetMapping("/reminders")
    public String list(HttpSession session, Model model) {
        String email = (String) session.getAttribute("userEmail");
        model.addAttribute("items", subscriptions.findByUserEmailOrderByCreatedAtDesc(email));
        return "reminders";
    }

    @PostMapping("/scholarships/{id}/remind")
    public String toggle(@PathVariable Long id, HttpSession session, RedirectAttributes flash) {
        String email = (String) session.getAttribute("userEmail");
        Scholarship s = scholarships.findById(id)
                .filter(Scholarship::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var existing = subscriptions.findByUserEmailAndScholarshipId(email, id);
        if (existing.isPresent()) {
            subscriptions.delete(existing.get());
            flash.addFlashAttribute("message", "Reminder turned off.");
        } else if (s.getLastDate() == null || s.isClosed()) {
            flash.addFlashAttribute("reminderError", "This scholarship has no upcoming last date to remind you about.");
        } else {
            subscriptions.save(new ReminderSubscription(email, s));
            flash.addFlashAttribute("message", "Done. We will email you before the last date.");
        }
        return "redirect:/scholarships/" + id;
    }

    @PostMapping("/reminders/{id}/remove")
    public String remove(@PathVariable Long id, HttpSession session, RedirectAttributes flash) {
        String email = (String) session.getAttribute("userEmail");
        subscriptions.findByUserEmailAndScholarshipId(email, id).ifPresent(subscriptions::delete);
        flash.addFlashAttribute("message", "Reminder removed.");
        return "redirect:/reminders";
    }
}
