package com.scholarshipguide.web;

import com.scholarshipguide.service.AccessService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;

public class AdminInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        HttpSession session = request.getSession(false);
        Object role = session == null ? null : session.getAttribute("role");
        if (!AccessService.ADMIN.equals(role)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "This page is for the admin only.");
            return false;
        }
        return true;
    }
}
