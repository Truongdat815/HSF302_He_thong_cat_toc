package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.ServiceCategoryDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceCategoryForm;

import java.util.List;

public interface ServiceCategoryService {
    List<ServiceCategoryDto> list();
    ServiceCategoryDto get(Long id);
    ServiceCategoryForm getEditForm(Long id);
    void create(ServiceCategoryForm form);
    void update(Long id, ServiceCategoryForm form);
    boolean deactivate(Long id);
    void activate(Long id);
}
