package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.*;
import com.BarbershopAppointmentBooking.mvc.dto.response.ScheduleViews.*;
import com.BarbershopAppointmentBooking.mvc.dto.request.ScheduleRequests;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;

/** DTO contract for branch hours, rosters, leave, availability and booking holds. */
public interface ScheduleService {
    ScheduleAvailabilityDto getAvailableSlots(Long branchId, Long barberId, LocalDate date, int durationMinutes);
    ScheduleAvailabilityDto getAvailableSlots(ScheduleRequests.SlotQuery input);
    boolean isBookingIntervalAvailable(ScheduleRequests.AvailabilityCheck input);
    boolean isBookingIntervalAvailable(ScheduleRequests.AvailabilityCheck input, boolean dutySubstitution);
    BranchDto saveBranch(Long id, ScheduleRequests.BranchInput input);
    BranchDto changeBranchStatus(Long id, ScheduleRequests.BranchStatus input);
    void saveWeeklyHours(ScheduleRequests.WeeklyHours input);
    List<BranchOpeningHourDto> getWeeklyHours(Long branchId);
    BranchScheduleDto saveHours(Long id, ScheduleRequests.Hours input);
    void cancelHours(Long id);
    void addPersonal(ScheduleRequests.Personal input);
    void cancelPersonal(Long id);
    void replaceRoster(ScheduleRequests.Roster request);
    List<DailyRosterView> assignDailyRosters(ScheduleRequests.DailyRoster request);
    DailyRosterView replaceDailyRosterBarber(ScheduleRequests.DutyReplacement request);
    boolean isDutySubstitution(Long branchId, LocalDate date, Long outgoingId, Long replacementId);
    List<DailyRosterView> getDailyRosters(Long branchId, LocalDate from, LocalDate to);
    BarberLeaveDto requestLeave(Long barberId, ScheduleRequests.Leave request);
    void cancelPendingLeave(Long leaveId, Long barberId);
    void decideLeave(Long leaveId, Long adminId, ScheduleRequests.Decision request);
    BarberScheduleDto reserveBooking(Long detailId);
    BarberScheduleDto reserveBooking(Long detailId, boolean dutySubstitution);
    void releaseBooking(Long detailId);
    BookingHoldDto createBookingHold(Long appointmentId, BigDecimal requiredAmount);
    void paymentRecorded(Long appointmentId);
    void adjustUnpaidInvoiceHold(Long holdId, BigDecimal invoiceTotal);
    void expireBookingHolds(Long branchId);
    Catalog getCatalog();
    ScheduleAvailabilityDto getAvailability(Long branchId,Long barberId,Long stageId,LocalDate date);
    List<HoursView> getHours(Long branchId,LocalDate from,LocalDate to);
    List<TemplateView> getTemplates(Long barberId);
    List<CalendarView> getCalendar(Long barberId,LocalDate from,LocalDate to);
    List<LeaveView> getLeaves(Long barberId);
    List<ConflictView> getConflicts(List<Long> ids);
    List<BranchDto> getBranches();
}
