package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.BarberPortfolioDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPortalRequests;
import com.BarbershopAppointmentBooking.mvc.dto.response.BarberPortalViews;
import java.time.LocalDate;
import java.util.List;

public interface BarberPortalService {
    BarberPortalViews.Profile getProfile(Long barberId);
    BarberPortalViews.Profile updateProfile(Long barberId, BarberPortalRequests.Profile input);
    BarberPortalViews.Profile uploadAvatar(Long barberId, BarberPortalRequests.ImageUpload input);
    List<BarberPortfolioDto> getPortfolio(Long barberId);
    BarberPortfolioDto addPortfolio(Long barberId, BarberPortalRequests.PortfolioUpload input);
    BarberPortfolioDto updatePortfolio(Long barberId, Long portfolioId, BarberPortalRequests.PortfolioMetadata input);
    List<BarberPortfolioDto> reorderPortfolio(Long barberId, BarberPortalRequests.PortfolioOrder input);
    void removePortfolio(Long barberId, Long portfolioId);
    BarberPortalViews.Dashboard getDashboard(Long barberId, LocalDate date);
    BarberPortalViews.Task getTask(Long barberId, Long detailId);
    BarberPortalViews.Task startTask(Long barberId, Long detailId);
    BarberPortalViews.Task completeTask(Long barberId, Long detailId, BarberPortalRequests.Completion input);
}
