package com.scholarshipguide.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import org.springframework.web.servlet.HandlerInterceptor;

public class CsrfInterceptor implements HandlerInterceptor {

    public static final String TOKEN = "csrf";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (request.getServletPath().startsWith("/internal/")) {
            return true;
        }
        HttpSession session = request.getSession();
        Object token = session.getAttribute(TOKEN);
        if (token == null) {
            token = UUID.randomUUID().toString();
            session.setAttribute(TOKEN, token);
        }
        if ("POST".equals(request.getMethod()) && !"/logout".equals(request.getServletPath())) {
            String sent = request.getParameter("_csrf");
            if (sent == null || !MessageDigest.isEqual(
                    sent.getBytes(StandardCharsets.UTF_8), token.toString().getBytes(StandardCharsets.UTF_8))) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid form token. Reload the page and try again.");
                return false;
            }
        }
        return true;
    }
}
