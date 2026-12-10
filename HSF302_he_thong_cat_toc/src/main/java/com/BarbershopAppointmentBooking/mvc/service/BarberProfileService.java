package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.response.BarberProfileViews;

import java.time.LocalDate;

public interface BarberProfileService {
    BarberProfileViews.ProfilePage getPublicProfile(Long barberId);

    BarberProfileViews.SlotLookupResponse lookupAvailableSlots(Long barberId, LocalDate date, Long serviceId);
}
