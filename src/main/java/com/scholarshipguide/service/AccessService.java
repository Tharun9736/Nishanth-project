package com.scholarshipguide.service;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AccessService {

    public static final String ADMIN = "ADMIN";
    public static final String USER = "USER";

    private final Set<String> adminEmails;

    public AccessService(@Value("${app.admin.email:admin@gmail.com}") String adminEmails) {
        this.adminEmails = Arrays.stream(adminEmails.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(String::toLowerCase)
                .collect(Collectors.toUnmodifiableSet());
    }

    public boolean isAdmin(String email) {
        return adminEmails.contains(email.trim().toLowerCase());
    }

    public String roleFor(String email) {
        return isAdmin(email) ? ADMIN : USER;
    }
}
