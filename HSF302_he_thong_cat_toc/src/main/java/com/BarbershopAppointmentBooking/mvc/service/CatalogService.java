package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.ServiceStageDto;
import com.BarbershopAppointmentBooking.mvc.dto.response.CatalogViews.*;

import java.time.LocalDate;
import java.util.List;

public interface CatalogService {
    Home home();
    List<LocalDate> bookingDates();
    List<ServiceStageDto> getActiveStages(Long serviceId);
    BarberCard getBarberProfile(Long barberId);
    Page<ServiceCard> findServices(Long branchId, Long categoryId, Long levelId, String query, String sort, int page);
    Page<BarberCard> findBarbers(Long branchId, Long categoryId, Long levelId, String query, String sort, int page);
    List<Option> branches();
    List<Option> categories();
    List<Option> levels();
}
