package com.scholarshipguide.web;

import com.scholarshipguide.model.Scholarship;
import com.scholarshipguide.repo.ApplicationRepository;
import com.scholarshipguide.repo.ReminderSubscriptionRepository;
import com.scholarshipguide.repo.ScholarshipRepository;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final ScholarshipRepository scholarships;
    private final ApplicationRepository applications;
    private final ReminderSubscriptionRepository reminders;

    public DashboardController(ScholarshipRepository scholarships, ApplicationRepository applications,
                               ReminderSubscriptionRepository reminders) {
        this.scholarships = scholarships;
        this.applications = applications;
        this.reminders = reminders;
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        if ("ADMIN".equals(session.getAttribute("role"))) {
            return "redirect:/admin";
        }
        String email = (String) session.getAttribute("userEmail");
        List<Scholarship> open = scholarships.findByActiveTrueOrderByLastDateAscNameAsc().stream()
                .filter(s -> !s.isClosed())
                .toList();
        model.addAttribute("email", email);
        model.addAttribute("openCount", open.size());
        model.addAttribute("myCount", applications.countByUserEmail(email));
        model.addAttribute("reminderCount", reminders.countByUserEmail(email));
        model.addAttribute("closing", open.stream().filter(s -> s.getLastDate() != null).limit(4).toList());
        return "dashboard";
    }
}
