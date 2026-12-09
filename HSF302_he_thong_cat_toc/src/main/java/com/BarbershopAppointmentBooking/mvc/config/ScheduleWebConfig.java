package com.BarbershopAppointmentBooking.mvc.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Keep management routes unavailable until the team's shared authentication is integrated. */
@Configuration
public class ScheduleWebConfig implements WebMvcConfigurer {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                // TODO TV1: replace this gate with shared role/CSRF checks and a server-side
                // authenticatedAccountId request attribute for the current account (never a client ID).
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Chức năng quản lý lịch đang chờ tích hợp xác thực của hệ thống.");
            }
        }).addPathPatterns("/api/schedule/admin/**", "/api/schedule/barber/**", "/api/barber/**", "/barber/**",
                "/admin/schedules", "/admin/schedules.html", "/barber/schedule",
                "/barber/schedule.html", "/barber/calendar", "/barber/calendar.html");
    }
}
