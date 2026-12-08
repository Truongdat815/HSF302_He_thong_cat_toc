package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Appointment;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentService;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.Service;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
public class AppointmentServiceDto {
    private Long id;
    private Long appointmentId;
    private Long serviceId;
    private Integer lineNo;
    private Long pricingBarberId;
    private BigDecimal agreedPrice;
    private String serviceNameSnapshot;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static AppointmentServiceDto convertToDto(AppointmentService entity) {
        if (entity == null) {
            return null;
        }

        AppointmentServiceDto dto = new AppointmentServiceDto();
        dto.id = entity.getId();
        dto.appointmentId = entity.getAppointment() == null ? null : entity.getAppointment().getId();
        dto.serviceId = entity.getService() == null ? null : entity.getService().getId();
        dto.lineNo = entity.getLineNo();
        dto.pricingBarberId = entity.getPricingBarber() == null ? null : entity.getPricingBarber().getId();
        dto.agreedPrice = entity.getAgreedPrice();
        dto.serviceNameSnapshot = entity.getServiceNameSnapshot();
        dto.status = entity.getStatus();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public AppointmentService convertToEntity(EntityManager entityManager) {
        AppointmentService entity = new AppointmentService();
        entity.setId(id);
        entity.setAppointment(DtoReferences.reference(entityManager, Appointment.class, appointmentId));
        entity.setService(DtoReferences.reference(entityManager, Service.class, serviceId));
        entity.setLineNo(lineNo);
        entity.setPricingBarber(DtoReferences.reference(entityManager, Barber.class, pricingBarberId));
        entity.setAgreedPrice(agreedPrice);
        entity.setServiceNameSnapshot(serviceNameSnapshot);
        entity.setStatus(status);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
