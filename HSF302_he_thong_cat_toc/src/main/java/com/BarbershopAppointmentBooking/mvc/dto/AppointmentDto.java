package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Appointment;
import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
public class AppointmentDto {
    private Long id;
    private String appointmentCode;
    private Long customerId;
    private Long branchId;
    private String status;
    private String contactName;
    private String contactPhone;
    private String note;
    private Integer cancelNoticeMinutes;
    private OffsetDateTime policyAcceptedAt;
    private OffsetDateTime cancelledAt;
    private String cancellationReason;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static AppointmentDto convertToDto(Appointment entity) {
        if (entity == null) {
            return null;
        }

        AppointmentDto dto = new AppointmentDto();
        dto.id = entity.getId();
        dto.appointmentCode = entity.getAppointmentCode();
        dto.customerId = entity.getCustomer() == null ? null : entity.getCustomer().getId();
        dto.branchId = entity.getBranch() == null ? null : entity.getBranch().getId();
        dto.status = entity.getStatus();
        dto.contactName = entity.getContactName();
        dto.contactPhone = entity.getContactPhone();
        dto.note = entity.getNote();
        dto.cancelNoticeMinutes = entity.getCancelNoticeMinutes();
        dto.policyAcceptedAt = entity.getPolicyAcceptedAt();
        dto.cancelledAt = entity.getCancelledAt();
        dto.cancellationReason = entity.getCancellationReason();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public Appointment convertToEntity(EntityManager entityManager) {
        Appointment entity = new Appointment();
        entity.setId(id);
        entity.setAppointmentCode(appointmentCode);
        entity.setCustomer(DtoReferences.reference(entityManager, Customer.class, customerId));
        entity.setBranch(DtoReferences.reference(entityManager, Branch.class, branchId));
        entity.setStatus(status);
        entity.setContactName(contactName);
        entity.setContactPhone(contactPhone);
        entity.setNote(note);
        entity.setCancelNoticeMinutes(cancelNoticeMinutes);
        entity.setPolicyAcceptedAt(policyAcceptedAt);
        entity.setCancelledAt(cancelledAt);
        entity.setCancellationReason(cancellationReason);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
