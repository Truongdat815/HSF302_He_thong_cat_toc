package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Appointment;
import com.BarbershopAppointmentBooking.mvc.entity.BookingHold;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter @Setter
public class BookingHoldDto {
    private Long id;
    private Long appointmentId;
    private BigDecimal requiredAmount;
    private OffsetDateTime createdAt;
    private OffsetDateTime expiresAt;
    private String status;
    private OffsetDateTime resolvedAt;

    public static BookingHoldDto convertToDto(BookingHold entity) {
        if (entity==null) return null;
        var dto=new BookingHoldDto();
        dto.id=entity.getId(); dto.appointmentId=entity.getAppointment().getId();
        dto.requiredAmount=entity.getRequiredAmount(); dto.createdAt=entity.getCreatedAt();
        dto.expiresAt=entity.getExpiresAt(); dto.status=entity.getStatus(); dto.resolvedAt=entity.getResolvedAt();
        return dto;
    }
    public BookingHold convertToEntity(EntityManager em) {
        var entity=new BookingHold(); entity.setId(id);
        entity.setAppointment(DtoReferences.reference(em,Appointment.class,appointmentId));
        entity.setRequiredAmount(requiredAmount); entity.setCreatedAt(createdAt); entity.setExpiresAt(expiresAt);
        entity.setStatus(status); entity.setResolvedAt(resolvedAt); return entity;
    }
}
