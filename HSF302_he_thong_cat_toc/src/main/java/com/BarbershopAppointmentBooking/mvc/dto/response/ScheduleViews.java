package com.BarbershopAppointmentBooking.mvc.dto.response;

import com.BarbershopAppointmentBooking.mvc.dto.*;

import java.time.*;
import java.util.List;

/** Response DTOs for schedule pages. */
public final class ScheduleViews {
    public record DailyRosterView(java.time.LocalDate date, List<String> barbers, List<Long> barberIds) {}
    private ScheduleViews() {}
    public record BarberView(Long id,Long branchId,String name) {}
    public record StageView(Long id,Long serviceId,Long branchId,String name,int durationMinutes,List<Long> barberIds) {}
    public record CalendarView(Long id,String type,OffsetDateTime start,OffsetDateTime end,String note,Long detailId,String customerName) {
        public static CalendarView convertToDto(BarberScheduleDto s, String customerName) {
            return new CalendarView(s.getId(),s.getType(),s.getStartsAt(),s.getEndsAt(),s.getNote(),s.getAppointmentDetailId(),customerName);
        }
    }
    public record LeaveView(Long id,Long barberId,String barberName,String timezone,OffsetDateTime start,OffsetDateTime end,
                            String reason,String status,String decisionNote,OffsetDateTime reviewedAt) {
        public static LeaveView convertToDto(BarberLeaveDto l, String name, String timezone) {
            return new LeaveView(l.getId(),l.getBarberId(),name,timezone,l.getStartsAt(),l.getEndsAt(),l.getReason(),l.getStatus(),l.getDecisionNote(),l.getReviewedAt());
        }
    }
    public record TemplateView(Long id,int dayOfWeek,LocalTime start,LocalTime end,String type,LocalDate effectiveFrom,LocalDate effectiveTo,String status) {
        public static TemplateView convertToDto(ScheduleTemplateDto t) {
            return new TemplateView(t.getId(),t.getDayOfWeek(),t.getStartsLocal(),t.getEndsLocal(),t.getType(),t.getEffectiveFrom(),t.getEffectiveTo(),t.getStatus());
        }
    }
    public record HoursView(Long id,Long branchId,String type,OffsetDateTime start,OffsetDateTime end,String note) {
        public static HoursView convertToDto(BranchScheduleDto s) {
            return new HoursView(s.getId(),s.getBranchId(),s.getType(),s.getStartsAt(),s.getEndsAt(),s.getNote());
        }
    }
    public record ConflictView(Long detailId,Long appointmentId,String code,String customer,String barber,OffsetDateTime start,OffsetDateTime end,String status) {}
    public record Catalog(List<BranchDto> branches, List<BarberView> barbers, List<StageView> stages, OffsetDateTime now, int bookingDays, int slotMinutes) {}
}
