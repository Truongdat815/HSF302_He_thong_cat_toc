package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Appointment;
import com.BarbershopAppointmentBooking.mvc.entity.Payment;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
public class PaymentDto {
    private Long id;
    private Long appointmentId;
    private Long originalPaymentId;
    private BigDecimal amount;
    private String method;
    private String type;
    private String status;
    private String transactionReference;
    private String idempotencyKey;
    private OffsetDateTime paidAt;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static PaymentDto convertToDto(Payment entity) {
        if (entity == null) {
            return null;
        }

        PaymentDto dto = new PaymentDto();
        dto.id = entity.getId();
        dto.appointmentId = entity.getAppointment() == null ? null : entity.getAppointment().getId();
        dto.originalPaymentId = entity.getOriginalPayment() == null ? null : entity.getOriginalPayment().getId();
        dto.amount = entity.getAmount();
        dto.method = entity.getMethod();
        dto.type = entity.getType();
        dto.status = entity.getStatus();
        dto.transactionReference = entity.getTransactionReference();
        dto.idempotencyKey = entity.getIdempotencyKey();
        dto.paidAt = entity.getPaidAt();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public Payment convertToEntity(EntityManager entityManager) {
        Payment entity = new Payment();
        entity.setId(id);
        entity.setAppointment(DtoReferences.reference(entityManager, Appointment.class, appointmentId));
        entity.setOriginalPayment(DtoReferences.reference(entityManager, Payment.class, originalPaymentId));
        entity.setAmount(amount);
        entity.setMethod(method);
        entity.setType(type);
        entity.setStatus(status);
        entity.setTransactionReference(transactionReference);
        entity.setIdempotencyKey(idempotencyKey);
        entity.setPaidAt(paidAt);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
