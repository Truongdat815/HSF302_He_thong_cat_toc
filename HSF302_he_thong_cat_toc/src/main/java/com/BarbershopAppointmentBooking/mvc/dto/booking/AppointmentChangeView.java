package com.BarbershopAppointmentBooking.mvc.dto.booking;

import java.time.OffsetDateTime;

public record AppointmentChangeView(Long id, Long appointmentId, Long detailId, String stageName,
                                    String originalBarber, String proposedBarber, OffsetDateTime originalStart,
                                    OffsetDateTime proposedStart, String note, String status) {}
