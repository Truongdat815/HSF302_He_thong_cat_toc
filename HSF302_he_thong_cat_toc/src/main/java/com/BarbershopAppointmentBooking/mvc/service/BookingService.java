package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.booking.AppointmentChangeView;
import com.BarbershopAppointmentBooking.mvc.dto.booking.AppointmentViewDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.BookingDraftDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.BookingRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.CancelRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.RescheduleRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.TimeSlotDto;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import com.BarbershopAppointmentBooking.mvc.entity.Service;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface BookingService {
    void proposeReschedule(RescheduleRequestDto request);
    void respondToReschedule(Long appointmentId, Long proposalId, Long customerId, boolean accept);
    void allowBarberReassignment(Long appointmentId, Long customerId);
    List<TimeSlotDto> getReassignmentSlots(Long appointmentScheduleId, Long targetBarberId, LocalDate date,
                                           boolean dutySubstitution, Long actorCustomerId, boolean isAdmin);
    default List<TimeSlotDto> getReassignmentSlots(Long appointmentScheduleId, Long targetBarberId, LocalDate date,
                                                   boolean dutySubstitution, boolean perStage,
                                                   Long actorCustomerId, boolean isAdmin) {
        return getReassignmentSlots(appointmentScheduleId, targetBarberId, date, dutySubstitution, actorCustomerId, isAdmin);
    }
    List<AppointmentChangeView> getLatestAppointmentChanges(List<Long> appointmentIds);
    List<Branch> getActiveBranches();

    List<Service> getActiveServices(Long branchId);

    List<Barber> getEligibleBarbers(Long branchId, List<Long> serviceIds);

    List<ServiceStage> getServiceStages(Long serviceId);

    BigDecimal resolveServicePrice(Long serviceId, Long barberId);

    int calculateTotalDurationMinutes(List<Long> serviceIds);

    List<TimeSlotDto> getAvailableSlots(Long branchId, List<Long> serviceIds, Long barberId, LocalDate date);

    AppointmentViewDto createBooking(BookingRequestDto request);

    AppointmentViewDto createMultiStageBooking(BookingRequestDto request);

    List<AppointmentViewDto> getCustomerAppointments(Long customerId, String tab, String keyword);

    List<AppointmentViewDto> getAdminAppointments(Long branchId, Long barberId, String status, LocalDate date, String keyword);

    AppointmentViewDto getAppointmentViewById(Long appointmentId);
    AppointmentViewDto getCustomerAppointment(Long appointmentId, Long customerId);

    AppointmentViewDto getAppointmentViewByCode(String appointmentCode);

    AppointmentViewDto rescheduleSchedule(RescheduleRequestDto request, Long actorCustomerId, boolean isAdmin);

    record RescheduleItemRequest(Long appointmentScheduleId, Long newBarberId, LocalTime newStartTime) {}

    AppointmentViewDto rescheduleAppointment(Long appointmentId, LocalDate newDate, List<RescheduleItemRequest> items,
                                             String reason, Long actorCustomerId, boolean isAdmin);

    AppointmentViewDto cancelAppointment(CancelRequestDto request, Long actorCustomerId, boolean isAdmin);
    boolean canBarberCancelPendingChange(Long detailId, Long barberId);
    void cancelPendingChangeAsBarber(Long detailId, Long barberId, String reason);
    void cancelOverdueAsBarber(Long detailId, Long barberId, String reason);
    List<Long> findExpiredAppointmentIds();
    boolean cancelIfExpired(Long appointmentId);

    BookingDraftDto prepareRebookDraft(Long appointmentId, Long customerId);
}
