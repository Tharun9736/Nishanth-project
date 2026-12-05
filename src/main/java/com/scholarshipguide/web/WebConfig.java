package com.scholarshipguide.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new CsrfInterceptor())
                .addPathPatterns("/**")
                .excludePathPatterns("/css/**", "/error");
        registry.addInterceptor(new LoginInterceptor())
                .addPathPatterns("/dashboard", "/scholarships", "/scholarships/**", "/my-applications",
                        "/photo-resizer", "/reminders", "/reminders/**", "/applications/**", "/files/**",
                        "/admin", "/admin/**");
        registry.addInterceptor(new AdminInterceptor())
                .addPathPatterns("/admin", "/admin/**");
    }
}
