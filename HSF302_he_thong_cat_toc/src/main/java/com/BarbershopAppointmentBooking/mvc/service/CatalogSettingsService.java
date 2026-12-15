package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberLevelForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceLevelPriceForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.SpecialtyForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminBarberViews.Settings;
import com.BarbershopAppointmentBooking.mvc.dto.response.CatalogViews.Option;
import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.util.List;

public interface CatalogSettingsService {
    Settings settings();
    List<Option> serviceOptions();
    BarberLevelForm getLevelForm(Long id);
    SpecialtyForm getSpecialtyForm(Long id);
    ServiceLevelPriceForm getPriceForm(Long id);
    BigDecimal levelBonusLimit();
    void saveLevel(Long id, @Valid BarberLevelForm form);
    void setLevelActive(Long id, boolean active);
    void saveSpecialty(Long id, @Valid SpecialtyForm form);
    void setSpecialtyActive(Long id, boolean active);
    void savePrice(@Valid ServiceLevelPriceForm form);
    void updatePrice(Long id, @Valid ServiceLevelPriceForm form);
    void deactivatePrice(Long id);
    void activatePrice(Long id);
}
