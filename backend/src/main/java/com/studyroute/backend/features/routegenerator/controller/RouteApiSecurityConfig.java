package com.studyroute.backend.features.routegenerator.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Authenticate before request body validation, limited to these four controllers. */
@Configuration
public class RouteApiSecurityConfig implements WebMvcConfigurer {
    private final RouteSessionGuard guard;
    public RouteApiSecurityConfig(RouteSessionGuard guard) { this.guard = guard; }
    @Override public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if (handler instanceof HandlerMethod method) {
                    Class<?> type = method.getBeanType();
                    if (SubjectController.class.isAssignableFrom(type) || TopicController.class.isAssignableFrom(type) ||
                        TopicPrerequisiteController.class.isAssignableFrom(type) || LearningRouteController.class.isAssignableFrom(type)) {
                        guard.requireStudent(request);
                    }
                }
                return true;
            }
        }).addPathPatterns("/api/v1/**");
    }
}
