package com.BarbershopAppointmentBooking.mvc.service;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import java.lang.reflect.Modifier;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ScheduleDtoContractTest {
    @Test void publicServiceContractsDoNotExposeEntities() {
        for(var type:List.of(ScheduleService.class, BarberPortalService.class)) {
            for(var method:type.getDeclaredMethods()) {
                if(!Modifier.isPublic(method.getModifiers()))continue;
                assertFalse(method.getGenericReturnType().getTypeName().contains(".entity."),method.toString());
                for(var parameter:method.getGenericParameterTypes())
                    assertFalse(parameter.getTypeName().contains(".entity."),method.toString());
            }
        }
    }

    @Test void servicesUseTraditionalLayerAndMatchingInterfaces() throws ClassNotFoundException {
        String base = "com.BarbershopAppointmentBooking.mvc";
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(org.springframework.stereotype.Service.class));
        var services = scanner.findCandidateComponents(base);
        assertFalse(services.isEmpty());
        for (var definition : services) {
            var implementation = Class.forName(definition.getBeanClassName());
            assertEquals(base + ".service.impl", implementation.getPackageName());
            assertTrue(implementation.getSimpleName().endsWith("Impl"));
            String interfaceName = implementation.getSimpleName().replaceFirst("Impl$", "");
            var contract = Class.forName(base + ".service." + interfaceName);
            assertTrue(contract.isInterface());
            assertTrue(contract.isAssignableFrom(implementation));
        }
    }
}
