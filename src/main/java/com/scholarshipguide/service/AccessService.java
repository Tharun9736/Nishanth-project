package com.scholarshipguide.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AccessService {

    public static final String ADMIN = "ADMIN";
    public static final String USER = "USER";

    private final String adminEmail;

    public AccessService(@Value("${app.admin.email:admin@gmail.com}") String adminEmail) {
        this.adminEmail = adminEmail.trim().toLowerCase();
    }

    public boolean isAdmin(String email) {
        return adminEmail.equals(email.trim().toLowerCase());
    }

    public String roleFor(String email) {
        return isAdmin(email) ? ADMIN : USER;
    }
}
