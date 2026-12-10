package com.BarbershopAppointmentBooking.mvc.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class PageRedirectConfig implements WebMvcConfigurer {
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        String[] pagePaths = {
                "/admin/barbers",
                "/admin/schedules",
                "/admin/services",
                "/barber/appointment-detail",
                "/barber/calendar",
                "/barber/dashboard",
                "/barber/profile",
                "/barber/schedule",
                "/customer/barbers",
                "/customer/booking-step3-time",
                "/customer/home",
                "/customer/services"
        };

        for (String path : pagePaths) {
            registry.addRedirectViewController(path + ".html", path).setKeepQueryParams(true);
        }
    }
}
