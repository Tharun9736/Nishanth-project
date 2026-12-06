package com.scholarshipguide.web;

import com.scholarshipguide.model.ApplicationStatus;
import com.scholarshipguide.model.Scholarship;
import com.scholarshipguide.model.ScholarshipApplication;
import com.scholarshipguide.model.ScholarshipField;
import com.scholarshipguide.repo.ApplicationFileRepository;
import com.scholarshipguide.repo.ApplicationRepository;
import com.scholarshipguide.repo.ReminderLogRepository;
import com.scholarshipguide.repo.ReminderSubscriptionRepository;
import com.scholarshipguide.repo.ScholarshipRepository;
import com.scholarshipguide.service.MailService;
import com.scholarshipguide.service.ReminderService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final int MAX_CUSTOM_FIELDS = 20;

    private final ScholarshipRepository scholarships;
    private final ApplicationRepository applications;
    private final ReminderService reminders;
    private final ReminderSubscriptionRepository subscriptions;
    private final ReminderLogRepository reminderLogs;
    private final ApplicationFileRepository files;
    private final MailService mail;

    public AdminController(ScholarshipRepository scholarships, ApplicationRepository applications,
                           ReminderService reminders, ReminderSubscriptionRepository subscriptions,
                           ReminderLogRepository reminderLogs, ApplicationFileRepository files, MailService mail) {
        this.scholarships = scholarships;
        this.applications = applications;
        this.reminders = reminders;
        this.subscriptions = subscriptions;
        this.reminderLogs = reminderLogs;
        this.files = files;
        this.mail = mail;
    }

    @PostMapping("/reminders/run")
    public String runReminders(RedirectAttributes flash) {
        int sent = reminders.sendDue();
        flash.addFlashAttribute("message", sent + " reminder email(s) sent.");
        return "redirect:/admin";
    }

    @GetMapping
    public String home(Model model) {
        List<ScholarshipApplication> all = applications.findAllByOrderByAppliedAtDesc();
        model.addAttribute("scholarshipCount", scholarships.count());
        model.addAttribute("activeCount", scholarships.countByActiveTrue());
        model.addAttribute("applicationCount", all.size());
        model.addAttribute("pendingCount", applications.countByStatus(ApplicationStatus.PENDING));
        model.addAttribute("approvedCount", applications.countByStatus(ApplicationStatus.APPROVED));
        model.addAttribute("rejectedCount", applications.countByStatus(ApplicationStatus.REJECTED));
        model.addAttribute("recent", all.stream().limit(5).toList());
        return "admin/home";
    }

    @GetMapping("/scholarships")
    public String scholarshipList(Model model) {
        List<Scholarship> items = scholarships.findAllByOrderByCreatedAtDesc();
        Map<Long, Long> appCounts = new HashMap<>();
        for (Scholarship s : items) {
            appCounts.put(s.getId(), applications.countByScholarshipId(s.getId()));
        }
        model.addAttribute("items", items);
        model.addAttribute("appCounts", appCounts);
        return "admin/scholarships";
    }

    @PostMapping("/scholarships/{id}/delete")
    @Transactional
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        Scholarship s = find(id);
        long appCount = applications.countByScholarshipId(id);
        List<Long> appIds = applications.findByScholarshipId(id).stream().map(ScholarshipApplication::getId).toList();
        if (!appIds.isEmpty()) {
            files.deleteForApplications(appIds);
        }
        applications.deleteByScholarshipId(id);
        subscriptions.deleteByScholarshipId(id);
        reminderLogs.deleteByScholarshipId(id);
        scholarships.delete(s);
        flash.addFlashAttribute("message", "Deleted " + s.getName()
                + (appCount > 0 ? " and its " + appCount + " application(s)." : "."));
        return "redirect:/admin/scholarships";
    }

    @GetMapping("/scholarships/new")
    public String newForm(Model model) {
        model.addAttribute("s", new Scholarship());
        model.addAttribute("rows", List.of());
        model.addAttribute("isNew", true);
        return "admin/scholarship-form";
    }

    @PostMapping("/scholarships")
    public String create(@RequestParam(defaultValue = "") String name,
                         @RequestParam(defaultValue = "") String type,
                         @RequestParam(defaultValue = "") String eligibility,
                         @RequestParam(defaultValue = "") String documents,
                         @RequestParam(defaultValue = "") String howToApply,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate lastDate,
                         HttpServletRequest request, Model model, RedirectAttributes flash) {
        Scholarship s = fill(new Scholarship(), name, type, eligibility, documents, howToApply, lastDate);
        return store(s, rawValues(request, "fieldLabel"), rawValues(request, "fieldValue"),
                true, "Scholarship added.", model, flash);
    }

    @GetMapping("/scholarships/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Scholarship s = find(id);
        model.addAttribute("s", s);
        model.addAttribute("rows", s.getFields());
        model.addAttribute("isNew", false);
        return "admin/scholarship-form";
    }

    @PostMapping("/scholarships/{id}")
    public String update(@PathVariable Long id,
                         @RequestParam(defaultValue = "") String name,
                         @RequestParam(defaultValue = "") String type,
                         @RequestParam(defaultValue = "") String eligibility,
                         @RequestParam(defaultValue = "") String documents,
                         @RequestParam(defaultValue = "") String howToApply,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate lastDate,
                         HttpServletRequest request, Model model, RedirectAttributes flash) {
        Scholarship s = fill(find(id), name, type, eligibility, documents, howToApply, lastDate);
        return store(s, rawValues(request, "fieldLabel"), rawValues(request, "fieldValue"),
                false, "Scholarship updated.", model, flash);
    }

    private List<String> rawValues(HttpServletRequest request, String name) {
        String[] values = request.getParameterValues(name);
        return values == null ? List.of() : Arrays.asList(values);
    }

    @PostMapping("/scholarships/{id}/toggle")
    public String toggle(@PathVariable Long id, RedirectAttributes flash) {
        Scholarship s = find(id);
        s.setActive(!s.isActive());
        scholarships.save(s);
        flash.addFlashAttribute("message", s.getName() + (s.isActive() ? " is now visible to users." : " is now hidden from users."));
        return "redirect:/admin/scholarships";
    }

    @GetMapping("/applications")
    public String applicationList(@RequestParam(required = false) ApplicationStatus status, Model model) {
        List<ScholarshipApplication> items = status == null
                ? applications.findAllByOrderByAppliedAtDesc()
                : applications.findByStatusOrderByAppliedAtDesc(status);
        model.addAttribute("items", items);
        model.addAttribute("filesByApp", items.isEmpty() ? Map.of()
                : ScholarshipController.group(files.info(items.stream().map(ScholarshipApplication::getId).toList())));
        model.addAttribute("filter", status);
        model.addAttribute("statuses", ApplicationStatus.values());
        return "admin/applications";
    }

    @PostMapping("/applications/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam ApplicationStatus status,
                               @RequestParam(defaultValue = "") String reason,
                               @RequestParam(required = false) ApplicationStatus filter,
                               RedirectAttributes flash) {
        ScholarshipApplication a = applications.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String back = filter == null ? "redirect:/admin/applications" : "redirect:/admin/applications?status=" + filter;
        String why = reason.trim();
        if (status == ApplicationStatus.REJECTED && why.isEmpty()) {
            flash.addFlashAttribute("error", "Please give a reason when rejecting an application.");
            return back;
        }
        if (why.length() > 1000) {
            flash.addFlashAttribute("error", "The reason is too long. Keep it under 1000 characters.");
            return back;
        }
        boolean changed = a.getStatus() != status || (status == ApplicationStatus.REJECTED && !why.equals(a.getStatusNote()));
        a.setStatus(status);
        a.setStatusNote(status == ApplicationStatus.REJECTED ? why : null);
        applications.save(a);
        if (changed && status != ApplicationStatus.PENDING) {
            try {
                mail.sendStatus(a.getUserEmail(), a.getScholarship().getName(), a.getScholarship().getId(),
                        status == ApplicationStatus.APPROVED, why);
            } catch (Exception e) {
                flash.addFlashAttribute("message", "Status updated, but the email could not be sent.");
                return back;
            }
        }
        flash.addFlashAttribute("message", "Status updated to " + status + ".");
        return back;
    }

    private String store(Scholarship s, List<String> labels, List<String> values, boolean isNew,
                         String doneMessage, Model model, RedirectAttributes flash) {
        List<ScholarshipField> rows = buildRows(s, labels, values);
        String error = validate(s);
        if (error == null) {
            error = validateRows(rows);
        }
        if (error != null) {
            model.addAttribute("s", s);
            model.addAttribute("rows", rows);
            model.addAttribute("isNew", isNew);
            model.addAttribute("error", error);
            return "admin/scholarship-form";
        }
        s.getFields().clear();
        s.getFields().addAll(rows);
        scholarships.save(s);
        flash.addFlashAttribute("message", doneMessage);
        return "redirect:/admin/scholarships";
    }

    private List<ScholarshipField> buildRows(Scholarship s, List<String> labels, List<String> values) {
        List<ScholarshipField> rows = new ArrayList<>();
        int count = labels == null ? 0 : labels.size();
        for (int i = 0; i < count; i++) {
            String label = labels.get(i) == null ? "" : labels.get(i).trim();
            String value = values != null && i < values.size() && values.get(i) != null ? values.get(i).trim() : "";
            if (label.isEmpty() && value.isEmpty()) {
                continue;
            }
            rows.add(new ScholarshipField(s, label, value, rows.size()));
        }
        return rows;
    }

    private String validateRows(List<ScholarshipField> rows) {
        if (rows.size() > MAX_CUSTOM_FIELDS) {
            return "You can add up to " + MAX_CUSTOM_FIELDS + " custom fields.";
        }
        for (ScholarshipField row : rows) {
            if (row.getLabel().isEmpty() || row.getValue().isEmpty()) {
                return "Each custom field needs both a name and a value.";
            }
            if (row.getLabel().length() > 100 || row.getValue().length() > 1000) {
                return "A custom field is too long. Names can be 100 characters and values 1000.";
            }
        }
        return null;
    }

    private Scholarship find(Long id) {
        return scholarships.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private Scholarship fill(Scholarship s, String name, String type, String eligibility, String documents,
                             String howToApply, LocalDate lastDate) {
        s.setName(name.trim());
        s.setType(blankToNull(type));
        s.setEligibility(blankToNull(eligibility));
        s.setDocuments(blankToNull(documents));
        s.setHowToApply(blankToNull(howToApply));
        s.setLastDate(lastDate);
        return s;
    }

    private String validate(Scholarship s) {
        List<String> missing = new ArrayList<>();
        if (s.getName().isEmpty()) {
            missing.add("Name");
        }
        if (s.getType() == null) {
            missing.add("Type");
        }
        if (s.getLastDate() == null) {
            missing.add("Last date");
        }
        if (s.getEligibility() == null) {
            missing.add("Eligibility");
        }
        if (s.getDocuments() == null) {
            missing.add("Documents required");
        }
        if (s.getHowToApply() == null) {
            missing.add("How to apply");
        }
        if (!missing.isEmpty()) {
            return "Please fill in: " + String.join(", ", missing) + ".";
        }
        if (s.getName().length() > 200) {
            return "Name is too long.";
        }
        if (s.getType().length() > 100) {
            return "Type is too long.";
        }
        if (s.getDocuments().lines().filter(l -> !l.isBlank()).count() > 10) {
            return "List at most 10 documents, one per line. Each one becomes an upload box for the student.";
        }
        for (String text : new String[] {s.getEligibility(), s.getDocuments(), s.getHowToApply()}) {
            if (text.length() > 4000) {
                return "Eligibility, documents and how to apply must each be under 4000 characters.";
            }
        }
        return null;
    }

    private String blankToNull(String value) {
        String trimmed = value == null ? "" : value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
