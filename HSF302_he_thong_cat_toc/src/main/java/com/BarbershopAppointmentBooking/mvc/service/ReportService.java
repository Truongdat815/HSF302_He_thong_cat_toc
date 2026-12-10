package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.response.ReportViews;

import java.time.LocalDate;

public interface ReportService {
    ReportViews.DashboardView getDashboard(Long branchId);

    ReportViews.ReportView getReport(LocalDate from, LocalDate to, String preset, Long branchId);
}
