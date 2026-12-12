package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentService;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.math.BigDecimal;

@Getter
@Setter
public class AppointmentScheduleDto {
    private Long id;
    private Long appointmentServiceId;
    private Long serviceStageId;
    private BigDecimal commissionBaseAmount;
    private OffsetDateTime startsAt;
    private OffsetDateTime endsAt;
    private String status;
    private String note;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static AppointmentScheduleDto convertToDto(AppointmentSchedule entity) {
        if (entity == null) {
            return null;
        }

        AppointmentScheduleDto dto = new AppointmentScheduleDto();
        dto.id = entity.getId();
        dto.appointmentServiceId = entity.getAppointmentService() == null ? null : entity.getAppointmentService().getId();
        dto.serviceStageId = entity.getServiceStage() == null ? null : entity.getServiceStage().getId();
        dto.commissionBaseAmount = entity.getCommissionBaseAmount();
        dto.startsAt = entity.getStartsAt();
        dto.endsAt = entity.getEndsAt();
        dto.status = entity.getStatus();
        dto.note = entity.getNote();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public AppointmentSchedule convertToEntity(EntityManager entityManager) {
        AppointmentSchedule entity = new AppointmentSchedule();
        entity.setId(id);
        entity.setAppointmentService(DtoReferences.reference(entityManager, AppointmentService.class, appointmentServiceId));
        entity.setServiceStage(DtoReferences.reference(entityManager, ServiceStage.class, serviceStageId));
        entity.setCommissionBaseAmount(commissionBaseAmount);
        entity.setStartsAt(startsAt);
        entity.setEndsAt(endsAt);
        entity.setStatus(status);
        entity.setNote(note);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
