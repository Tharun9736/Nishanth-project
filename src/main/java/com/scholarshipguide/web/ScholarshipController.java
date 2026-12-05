package com.scholarshipguide.web;

import com.scholarshipguide.model.ApplicationFile;
import com.scholarshipguide.model.ApplicationStatus;
import com.scholarshipguide.model.Scholarship;
import com.scholarshipguide.model.ScholarshipApplication;
import com.scholarshipguide.repo.ApplicationFileRepository;
import com.scholarshipguide.repo.ApplicationRepository;
import com.scholarshipguide.repo.ReminderSubscriptionRepository;
import com.scholarshipguide.repo.ScholarshipRepository;
import com.scholarshipguide.service.DocumentService;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ScholarshipController {

    private static final Pattern PHONE = Pattern.compile("^[0-9]{10}$");

    private final ScholarshipRepository scholarships;
    private final ApplicationRepository applications;
    private final ReminderSubscriptionRepository reminders;
    private final ApplicationFileRepository files;
    private final DocumentService documents;

    public ScholarshipController(ScholarshipRepository scholarships, ApplicationRepository applications,
                                 ReminderSubscriptionRepository reminders, ApplicationFileRepository files,
                                 DocumentService documents) {
        this.scholarships = scholarships;
        this.applications = applications;
        this.reminders = reminders;
        this.files = files;
        this.documents = documents;
    }

    @GetMapping("/scholarships")
    public String list(@RequestParam(required = false) String q, Model model) {
        String needle = q == null ? "" : q.trim().toLowerCase();
        List<Scholarship> items = scholarships.findByActiveTrueOrderByLastDateAscNameAsc().stream()
                .filter(s -> needle.isEmpty()
                        || s.getName().toLowerCase().contains(needle)
                        || (s.getType() != null && s.getType().toLowerCase().contains(needle)))
                .toList();
        model.addAttribute("items", items);
        model.addAttribute("q", q == null ? "" : q);
        return "scholarships/list";
    }

    @GetMapping("/scholarships/{id}")
    public String detail(@PathVariable Long id, HttpSession session, Model model) {
        return render(id, session, model, null, "", "", "");
    }

    @PostMapping("/scholarships/{id}/apply")
    @Transactional
    public String apply(@PathVariable Long id,
                        @RequestParam String fullName,
                        @RequestParam(defaultValue = "") String phone,
                        @RequestParam(defaultValue = "") String note,
                        @RequestParam(value = "files", required = false) List<MultipartFile> uploads,
                        HttpSession session, Model model, RedirectAttributes flash) {
        Scholarship s = find(id);
        String email = (String) session.getAttribute("userEmail");
        String name = fullName.trim();
        String mobile = phone.trim();
        String message = note.trim();

        String error = validate(session, s, name, mobile, message);
        List<DocumentService.Doc> docs = null;
        if (error == null) {
            try {
                docs = documents.read(documents.slots(s), uploads);
            } catch (IllegalArgumentException e) {
                error = e.getMessage();
            } catch (IOException e) {
                error = "Could not read the uploaded file. Try again.";
            }
        }
        if (error != null) {
            return render(id, session, model, error, fullName, phone, note);
        }
        if (applications.existsByUserEmailAndScholarshipId(email, id)) {
            flash.addFlashAttribute("message", "You have already applied for " + s.getName() + ".");
            return "redirect:/my-applications";
        }
        ScholarshipApplication saved = applications.save(new ScholarshipApplication(email, s, name,
                mobile.isEmpty() ? null : mobile, message.isEmpty() ? null : message));
        saveFiles(saved.getId(), docs);
        flash.addFlashAttribute("message", "Application submitted for " + s.getName() + ".");
        return "redirect:/my-applications";
    }

    @PostMapping("/applications/{appId}/resubmit")
    @Transactional
    public String resubmit(@PathVariable Long appId,
                           @RequestParam String fullName,
                           @RequestParam(defaultValue = "") String phone,
                           @RequestParam(defaultValue = "") String note,
                           @RequestParam(value = "files", required = false) List<MultipartFile> uploads,
                           HttpSession session, Model model, RedirectAttributes flash) {
        String email = (String) session.getAttribute("userEmail");
        ScholarshipApplication app = applications.findById(appId)
                .filter(a -> a.getUserEmail().equals(email))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (app.getStatus() != ApplicationStatus.REJECTED) {
            flash.addFlashAttribute("message", "Only rejected applications can be resubmitted.");
            return "redirect:/my-applications";
        }
        Scholarship s = app.getScholarship();
        String name = fullName.trim();
        String mobile = phone.trim();
        String message = note.trim();

        String error = validate(session, s, name, mobile, message);
        List<DocumentService.Doc> docs = null;
        if (error == null) {
            try {
                docs = documents.read(documents.slots(s), uploads);
            } catch (IllegalArgumentException e) {
                error = e.getMessage();
            } catch (IOException e) {
                error = "Could not read the uploaded file. Try again.";
            }
        }
        if (error != null) {
            return render(s.getId(), session, model, error, fullName, phone, note);
        }
        app.resubmit(name, mobile.isEmpty() ? null : mobile, message.isEmpty() ? null : message);
        applications.save(app);
        files.deleteForApplication(appId);
        saveFiles(appId, docs);
        flash.addFlashAttribute("message", "Resubmitted. The admin will review your application again.");
        return "redirect:/my-applications";
    }

    @GetMapping("/my-applications")
    public String mine(HttpSession session, Model model) {
        String email = (String) session.getAttribute("userEmail");
        List<ScholarshipApplication> items = applications.findByUserEmailOrderByAppliedAtDesc(email);
        model.addAttribute("items", items);
        model.addAttribute("filesByApp", filesByApp(items));
        return "applications/mine";
    }

    static Map<Long, List<ApplicationFileRepository.Info>> group(List<ApplicationFileRepository.Info> infos) {
        return infos.stream().collect(Collectors.groupingBy(ApplicationFileRepository.Info::getApplicationId));
    }

    private Map<Long, List<ApplicationFileRepository.Info>> filesByApp(List<ScholarshipApplication> items) {
        if (items.isEmpty()) {
            return Map.of();
        }
        return group(files.info(items.stream().map(ScholarshipApplication::getId).toList()));
    }

    private void saveFiles(Long applicationId, List<DocumentService.Doc> docs) {
        for (DocumentService.Doc doc : docs) {
            files.save(new ApplicationFile(applicationId, doc.label(), doc.name(), doc.type(), doc.data()));
        }
    }

    private String validate(HttpSession session, Scholarship s, String name, String mobile, String message) {
        if ("ADMIN".equals(session.getAttribute("role"))) {
            return "Admin accounts manage scholarships and cannot apply.";
        }
        if (s.isClosed()) {
            return "Applications for this scholarship are closed.";
        }
        if (name.isEmpty() || name.length() > 120) {
            return "Please enter your full name.";
        }
        if (!mobile.isEmpty() && !PHONE.matcher(mobile).matches()) {
            return "Enter a 10 digit mobile number, or leave it empty.";
        }
        if (message.length() > 1000) {
            return "The note is too long. Keep it under 1000 characters.";
        }
        return null;
    }

    private Scholarship find(Long id) {
        return scholarships.findById(id)
                .filter(Scholarship::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private String render(Long id, HttpSession session, Model model, String error,
                          String fullName, String phone, String note) {
        Scholarship s = find(id);
        String email = (String) session.getAttribute("userEmail");
        ScholarshipApplication mine = applications.findByUserEmailAndScholarshipId(email, id).orElse(null);
        boolean rejected = mine != null && mine.getStatus() == ApplicationStatus.REJECTED;
        if (rejected && fullName.isEmpty()) {
            fullName = mine.getFullName();
            phone = mine.getPhone() == null ? "" : mine.getPhone();
            note = mine.getNote() == null ? "" : mine.getNote();
        }
        model.addAttribute("s", s);
        model.addAttribute("slots", documents.slots(s));
        model.addAttribute("myApp", mine);
        model.addAttribute("applied", mine != null);
        model.addAttribute("rejected", rejected);
        model.addAttribute("reminded", reminders.existsByUserEmailAndScholarshipId(email, id));
        if (error != null) {
            model.addAttribute("error", error);
        }
        model.addAttribute("fullName", fullName);
        model.addAttribute("phone", phone);
        model.addAttribute("note", note);
        return "scholarships/detail";
    }
}
