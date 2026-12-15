package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.ServiceCategoryDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceCategoryForm;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceCategory;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceCategoryRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceRepository;
import com.BarbershopAppointmentBooking.mvc.service.ServiceCategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ServiceCategoryServiceImpl implements ServiceCategoryService {

    private static final String ACTIVE = "ACTIVE";
    private static final String INACTIVE = "INACTIVE";

    private final ServiceCategoryRepository categories;
    private final ServiceRepository services;
    private final Clock clock;

    @Override
    public List<ServiceCategoryDto> list() {
        return categories.findAllByOrderByNameAscIdAsc().stream()
                .map(ServiceCategoryDto::convertToDto)
                .toList();
    }

    @Override
    public ServiceCategoryDto get(Long id) {
        return ServiceCategoryDto.convertToDto(requireCategory(id));
    }

    @Override
    public ServiceCategoryForm getEditForm(Long id) {
        ServiceCategoryDto category = get(id);
        ServiceCategoryForm form = new ServiceCategoryForm();
        form.setName(category.getName());
        form.setDescription(category.getDescription());
        return form;
    }

    @Override
    @Transactional
    public void create(ServiceCategoryForm form) {
        ServiceCategory category = new ServiceCategory();
        category.setStatus(ACTIVE);
        OffsetDateTime now = OffsetDateTime.now(clock);
        category.setCreatedAt(now);
        save(category, form, now);
    }

    @Override
    @Transactional
    public void update(Long id, ServiceCategoryForm form) {
        save(requireCategory(id), form, OffsetDateTime.now(clock));
    }

    @Override
    @Transactional
    public boolean deactivate(Long id) {
        ServiceCategory category = categories.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy danh mục."));
        if (INACTIVE.equals(category.getStatus())) {
            return true;
        }
        if (services.existsByServiceCategoryIdAndStatus(id, ACTIVE)) {
            return false;
        }
        category.setStatus(INACTIVE);
        category.setUpdatedAt(OffsetDateTime.now(clock));
        return true;
    }

    @Override
    @Transactional
    public void activate(Long id) {
        ServiceCategory category = categories.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy danh mục."));
        if (ACTIVE.equals(category.getStatus())) {
            return;
        }
        category.setStatus(ACTIVE);
        category.setUpdatedAt(OffsetDateTime.now(clock));
    }

    private void save(ServiceCategory category, ServiceCategoryForm form, OffsetDateTime now) {
        category.setName(form.getName());
        category.setDescription(form.getDescription());
        category.setUpdatedAt(now);
        categories.saveAndFlush(category);
    }

    private ServiceCategory requireCategory(Long id) {
        return categories.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy danh mục."));
    }
}
