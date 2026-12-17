package com.BarbershopAppointmentBooking.mvc.dto.response;

import com.BarbershopAppointmentBooking.mvc.dto.PaymentAllocationDto;
import com.BarbershopAppointmentBooking.mvc.dto.PaymentDto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/** Read-only view DTOs for payment collection, refund, and hold status. */
public final class PaymentViews {
    private PaymentViews() {}

    public record HoldInfo(
            Long id,
            String status,
            BigDecimal requiredAmount,
            OffsetDateTime expiresAt,
            OffsetDateTime resolvedAt
    ) {}

    public record ServiceLineSummary(
            Long appointmentServiceId,
            Integer lineNo,
            String serviceName,
            String status,
            BigDecimal agreedPrice,
            BigDecimal netPaid,
            BigDecimal remaining
    ) {}

    public record AppointmentSummary(
            Long appointmentId,
            String appointmentCode,
            String status,
            String branchName,
            String contactName,
            String contactPhone,
            BigDecimal agreedTotal,
            BigDecimal collectedTotal,
            BigDecimal refundedTotal,
            BigDecimal netPaid,
            BigDecimal remaining,
            HoldInfo bookingHold,
            List<ServiceLineSummary> lines,
            boolean canCollect,
            boolean depositOnlyCollection,
            BigDecimal collectibleAmount,
            String collectionBlockedReason
    ) {
        public BigDecimal refundDue() {
            if (!"CANCELLED".equals(status)) return BigDecimal.ZERO;
            return lines.stream().map(line -> line.netPaid()
                    .subtract("CANCELLED".equals(line.status()) ? BigDecimal.ZERO : line.agreedPrice())
                    .max(BigDecimal.ZERO)).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
    }

    public record AppointmentOption(
            Long appointmentId,
            String appointmentCode,
            String contactName,
            String contactPhone,
            String branchName,
            String status,
            BigDecimal agreedTotal,
            BigDecimal netPaid,
            BigDecimal remaining,
            String holdStatus
    ) {}

    public record AllocationView(
            Long appointmentServiceId,
            String serviceName,
            BigDecimal amount,
            BigDecimal alreadyRefunded,
            BigDecimal refundableRemaining
    ) {}

    public record PaymentRow(
            Long id,
            Long appointmentId,
            String appointmentCode,
            String contactName,
            String contactPhone,
            String branchName,
            Long originalPaymentId,
            String type,
            String status,
            String method,
            BigDecimal amount,
            String transactionReference,
            String idempotencyKey,
            OffsetDateTime paidAt,
            OffsetDateTime createdAt,
            BigDecimal refundedTotal,
            BigDecimal refundableRemaining,
            List<AllocationView> allocations
    ) {}

    public record AdminPageData(
            List<AppointmentOption> appointmentOptions,
            AppointmentSummary selectedAppointment,
            List<PaymentRow> payments,
            BigDecimal totalCollected,
            BigDecimal totalRefunded,
            BigDecimal netTotal
    ) {}

    public record RecordedResult(
            PaymentDto payment,
            List<PaymentAllocationDto> allocations,
            boolean idempotentReplay,
            boolean holdConfirmedNow,
            String holdStatus,
            String appointmentStatus
    ) {}
}
