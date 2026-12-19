package com.BarbershopAppointmentBooking.mvc.config;

import com.BarbershopAppointmentBooking.mvc.controller.BookingController;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@Configuration(proxyBeanMethods = false)
public class SwaggerConfig {
    // Include view controllers in the documentation without changing how Spring MVC handles them.
    @Bean
    SmartInitializingSingleton documentMvcControllers(
            @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings) {
        return () -> {
            var controllers = mappings.getHandlerMethods().values().stream()
                    .map(handler -> handler.getBeanType())
                    .filter(type -> type.getPackageName().equals(BookingController.class.getPackageName()))
                    .distinct()
                    .toArray(Class<?>[]::new);
            SpringDocUtils.getConfig().addRestControllers(controllers);
        };
    }
}
