package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.BadgeRuleDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.BadgeRuleForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.BadgeViews;

import java.util.List;

public interface BadgeRuleService {
    BadgeViews.AdminPageData getAdminPage();

    BadgeRuleDto getRule(Long id);

    BadgeRuleDto createRule(BadgeRuleForm form);

    BadgeRuleDto updateRule(Long id, BadgeRuleForm form);

    BadgeRuleDto setActive(Long id, boolean active);

    List<BadgeViews.BarberQualificationPreview> getLiveQualificationPreview();
}
