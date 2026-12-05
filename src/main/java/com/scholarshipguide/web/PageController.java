package com.scholarshipguide.web;

import com.scholarshipguide.service.AccessService;
import com.scholarshipguide.service.OtpException;
import com.scholarshipguide.service.OtpService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.regex.Pattern;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PageController {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final String PENDING = "pendingEmail";
    private static final String USER = "userEmail";
    private static final String ROLE = "role";

    private final OtpService otp;
    private final AccessService access;

    public PageController(OtpService otp, AccessService access) {
        this.otp = otp;
        this.access = access;
    }

    @GetMapping("/")
    public String index(HttpSession session, Model model) {
        model.addAttribute("loggedIn", session.getAttribute(USER) != null);
        return "index";
    }

    @GetMapping("/login")
    public String loginForm() {
        return "login";
    }

    @PostMapping("/login")
    public String requestOtp(@RequestParam String email, HttpSession session, Model model) {
        if (!EMAIL.matcher(email.trim()).matches()) {
            model.addAttribute("error", "Please enter a valid email address.");
            return "login";
        }
        try {
            otp.sendOtp(email);
        } catch (OtpException e) {
            model.addAttribute("error", e.getMessage());
            return "login";
        }
        session.setAttribute(PENDING, OtpService.normalize(email));
        return "redirect:/verify";
    }

    @GetMapping("/verify")
    public String verifyForm(HttpSession session, Model model) {
        Object pending = session.getAttribute(PENDING);
        if (pending == null) {
            return "redirect:/login";
        }
        model.addAttribute("email", pending);
        return "verify";
    }

    @PostMapping("/verify")
    public String verify(@RequestParam String code, HttpServletRequest request, Model model) {
        HttpSession session = request.getSession();
        Object pending = session.getAttribute(PENDING);
        if (pending == null) {
            return "redirect:/login";
        }
        if (!otp.verify(pending.toString(), code)) {
            model.addAttribute("email", pending);
            model.addAttribute("error", "That code is wrong or has expired.");
            return "verify";
        }
        request.changeSessionId();
        session.removeAttribute(PENDING);
        String role = access.roleFor(pending.toString());
        session.setAttribute(USER, pending);
        session.setAttribute(ROLE, role);
        return AccessService.ADMIN.equals(role) ? "redirect:/admin" : "redirect:/dashboard";
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
}
