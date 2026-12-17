package com.BarbershopAppointmentBooking.mvc.dto.response;

import com.BarbershopAppointmentBooking.mvc.dto.*;
import java.time.*;
import java.util.List;

public final class BarberPortalViews {
    private BarberPortalViews() {}
    public record Profile(Long id, String name, String branchName, String timezone, String levelName,
                          String avatarUrl, String bio, String instagramUrl) {
        public static Profile convertToDto(BarberDto barber, AccountDto account, BranchDto branch, String levelName) {
            return new Profile(barber.getId(),account.getFullName(),branch.getName(),branch.getTimezone(),levelName,
                    barber.getAvatarUrl(),barber.getBio(),barber.getInstagramUrl());
        }
    }
    public record Task(Long id, Long appointmentId, String code, String serviceName, String stageName,
                       String customerName, String contactPhone, OffsetDateTime start, OffsetDateTime end,
                       String status, String bookingStatus, String paymentStatus, String taskDescription,
                       String appointmentNote, String note, String timezone, String cancellationReason,
                       OffsetDateTime appointmentEnd, boolean overdue) {
        public static Task convertToDto(AppointmentDetailDto detail, AppointmentDto booking,
                AppointmentServiceDto line, ServiceStageDto stage, String paymentStatus, String timezone,
                OffsetDateTime appointmentEnd, boolean overdue) {
            return new Task(detail.getId(),booking.getId(),booking.getAppointmentCode(),line.getServiceNameSnapshot(),
                    stage.getName(),booking.getContactName(),booking.getContactPhone(),detail.getStartsAt(),detail.getEndsAt(),
                    detail.getStatus(),booking.getStatus(),paymentStatus,detail.getTaskDescription(),booking.getNote(),detail.getNote(),timezone,
                    booking.getCancellationReason(),appointmentEnd,overdue);
        }
    }
    public record Dashboard(LocalDate date, String timezone, long total, long pending, long confirmed,
                            long inProgress, long completed, long cancelled, List<Task> tasks) {}
}
