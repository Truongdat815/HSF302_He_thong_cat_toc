package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentService;
import com.BarbershopAppointmentBooking.mvc.entity.Payment;
import com.BarbershopAppointmentBooking.mvc.entity.PaymentAllocation;
import com.BarbershopAppointmentBooking.mvc.entity.PaymentAllocationId;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class PaymentAllocationDto {
    private Long paymentId;
    private Long appointmentServiceId;
    private BigDecimal amount;

    public static PaymentAllocationDto convertToDto(PaymentAllocation entity) {
        if (entity == null) {
            return null;
        }

        PaymentAllocationDto dto = new PaymentAllocationDto();
        PaymentAllocationId key = entity.getId();
        dto.paymentId = key == null ? null : key.getPaymentId();
        if (dto.paymentId == null && entity.getPayment() != null) {
            dto.paymentId = entity.getPayment().getId();
        }
        dto.appointmentServiceId = key == null ? null : key.getAppointmentServiceId();
        if (dto.appointmentServiceId == null && entity.getAppointmentService() != null) {
            dto.appointmentServiceId = entity.getAppointmentService().getId();
        }
        dto.amount = entity.getAmount();
        return dto;
    }

    public PaymentAllocation convertToEntity(EntityManager entityManager) {
        PaymentAllocation entity = new PaymentAllocation();
        PaymentAllocationId key = new PaymentAllocationId();
        key.setPaymentId(paymentId);
        entity.setPayment(DtoReferences.reference(entityManager, Payment.class, paymentId));
        key.setAppointmentServiceId(appointmentServiceId);
        entity.setAppointmentService(DtoReferences.reference(entityManager, AppointmentService.class, appointmentServiceId));
        entity.setAmount(amount);
        entity.setId(key);
        return entity;
    }
}
