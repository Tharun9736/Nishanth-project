package com.scholarshipguide.service;

import com.scholarshipguide.model.AppUser;
import com.scholarshipguide.model.OtpToken;
import com.scholarshipguide.repo.AppUserRepository;
import com.scholarshipguide.repo.OtpTokenRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OtpService {

    private static final int EXPIRY_MINUTES = 10;
    private static final int MAX_ATTEMPTS = 5;
    private static final Logger log = LoggerFactory.getLogger(OtpService.class);

    private final boolean demoEnabled;
    private final int maxRequestsPerHour;
    private final SecureRandom random = new SecureRandom();
    private final OtpTokenRepository tokens;
    private final AppUserRepository users;
    private final MailService mail;
    private final String demoOtp;
    private final String demoEmail;

    public OtpService(OtpTokenRepository tokens, AppUserRepository users, MailService mail,
                      @Value("${app.demo.otp:}") String demoOtp,
                      @Value("${app.demo.otp-email:}") String demoEmail,
                      @Value("${app.otp.max-requests-per-hour:5}") int maxRequestsPerHour,
                      @Value("${app.demo.enabled:false}") boolean demoEnabled) {
        this.demoEnabled = demoEnabled;
        this.maxRequestsPerHour = maxRequestsPerHour;
        this.tokens = tokens;
        this.users = users;
        this.mail = mail;
        this.demoOtp = demoOtp.trim();
        this.demoEmail = demoEmail.trim().toLowerCase();
    }

    @Transactional
    public void sendOtp(String rawEmail) {
        String email = normalize(rawEmail);
        boolean demo = isDemo(email);
        if (!demo) {
            long recent = tokens.countByEmailAndCreatedAtAfter(email, LocalDateTime.now().minusHours(1));
            if (recent >= maxRequestsPerHour) {
                throw new OtpException("Too many code requests. Please try again in an hour.");
            }
        }
        String code = demo ? demoOtp : String.format("%06d", random.nextInt(1_000_000));
        tokens.save(new OtpToken(email, hash(email, code), LocalDateTime.now().plusMinutes(EXPIRY_MINUTES)));
        if (!demo) {
            try {
                mail.sendOtp(email, code, EXPIRY_MINUTES);
            } catch (RuntimeException e) {
                log.error("Could not send the login code to {}: {}", email, e.getMessage());
                throw new OtpException("We could not send the email right now. Please try again in a minute.");
            }
        }
    }

    private boolean isDemo(String email) {
        return demoEnabled && !demoOtp.isEmpty() && !demoEmail.isEmpty() && demoEmail.equals(email);
    }

    @Transactional
    public boolean verify(String rawEmail, String code) {
        String email = normalize(rawEmail);
        Optional<OtpToken> latest = tokens.findFirstByEmailAndUsedFalseOrderByCreatedAtDesc(email);
        if (latest.isEmpty()) {
            return false;
        }
        OtpToken token = latest.get();
        if (token.getExpiresAt().isBefore(LocalDateTime.now()) || token.getAttempts() >= MAX_ATTEMPTS) {
            return false;
        }
        token.setAttempts(token.getAttempts() + 1);
        if (!MessageDigest.isEqual(
                hash(email, code.trim()).getBytes(StandardCharsets.UTF_8),
                token.getCodeHash().getBytes(StandardCharsets.UTF_8))) {
            tokens.save(token);
            return false;
        }
        token.setUsed(true);
        tokens.save(token);
        if (users.findByEmail(email).isEmpty()) {
            users.save(new AppUser(email));
        }
        return true;
    }

    public static String normalize(String email) {
        return email.trim().toLowerCase();
    }

    private static String hash(String email, String code) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((email + ":" + code).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
