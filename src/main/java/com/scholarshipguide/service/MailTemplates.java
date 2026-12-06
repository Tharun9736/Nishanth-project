package com.scholarshipguide.service;

import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

@Service
public class MailTemplates {

    private final SpringTemplateEngine engine;
    private final String siteUrl;

    public MailTemplates(SpringTemplateEngine engine,
                         @Value("${app.base-url:http://localhost:8080}") String baseUrl) {
        this.engine = engine;
        String trimmed = baseUrl.trim();
        this.siteUrl = trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }

    public String siteUrl() {
        return siteUrl;
    }

    public String render(String name, Map<String, Object> variables) {
        Context context = new Context(Locale.ENGLISH);
        context.setVariables(variables);
        context.setVariable("siteUrl", siteUrl);
        return engine.process("mail/" + name, context);
    }
}
