package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.BarberLevelDto;
import com.BarbershopAppointmentBooking.mvc.dto.ServiceLevelPriceDto;
import com.BarbershopAppointmentBooking.mvc.dto.SpecialtyDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.BarberLevelForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceLevelPriceForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.SpecialtyForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminBarberViews.PriceRow;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminBarberViews.Settings;
import com.BarbershopAppointmentBooking.mvc.dto.response.CatalogViews.Option;
import com.BarbershopAppointmentBooking.mvc.entity.BarberLevel;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceLevelPrice;
import com.BarbershopAppointmentBooking.mvc.entity.Specialty;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.*;
import com.BarbershopAppointmentBooking.mvc.service.CatalogSettingsService;
import com.BarbershopAppointmentBooking.mvc.service.PricingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Validated
@Transactional(readOnly = true)
public class CatalogSettingsServiceImpl implements CatalogSettingsService {
    private static final String ACTIVE = "ACTIVE";
    private static final String INACTIVE = "INACTIVE";

    private final BarberLevelRepository levels;
    private final BarberRepository barbers;
    private final SpecialtyRepository specialties;
    private final ServiceRepository services;
    private final ServiceLevelPriceRepository prices;
    private final PricingService pricing;
    private final Clock clock;

    @Override
    public Settings settings() {
        return new Settings(levels.findAllByOrderByRankOrderAscIdAsc().stream().map(BarberLevelDto::convertToDto).toList(),
                specialties.findAllByOrderByNameAscIdAsc().stream().map(SpecialtyDto::convertToDto).toList(),
                prices.findAllByOrderByIdAsc().stream().map(price -> new PriceRow(ServiceLevelPriceDto.convertToDto(price),
                        price.getService().getName(), price.getService().getBranch().getName(),
                        price.getBarberLevel().getName())).toList());
    }

    @Override
    public List<Option> serviceOptions() {
        return services.findByStatusAndBranchStatusAndServiceCategoryStatusOrderByIdAsc(ACTIVE, ACTIVE, ACTIVE)
                .stream().map(service -> new Option(service.getId(), service.getName() + " · " + service.getBranch().getName())).toList();
    }

    @Override
    public BarberLevelForm getLevelForm(Long id) {
        BarberLevelForm form = new BarberLevelForm();
        if (id != null) {
            levels.findById(id).ifPresent(level -> {
                form.setName(level.getName());
                form.setDescription(level.getDescription());
                form.setRankOrder(level.getRankOrder());
            });
        }
        return form;
    }

    @Override
    public SpecialtyForm getSpecialtyForm(Long id) {
        SpecialtyForm form = new SpecialtyForm();
        if (id != null) {
            specialties.findById(id).ifPresent(specialty -> {
                form.setName(specialty.getName());
                form.setDescription(specialty.getDescription());
            });
        }
        return form;
    }

    @Override
    @Transactional
    public void saveLevel(Long id, BarberLevelForm form) {
        BarberLevel level = id == null ? new BarberLevel() : requireLevel(id);
        boolean duplicate = id == null
                ? levels.existsByName(form.getName()) || levels.existsByRankOrder(form.getRankOrder())
                : levels.existsByNameAndIdNot(form.getName(), id) || levels.existsByRankOrderAndIdNot(form.getRankOrder(), id);
        if (duplicate) {
            throw new CatalogValidationException("Tên hoặc thứ hạng cấp bậc đã được sử dụng.");
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (id == null) {
            level.setCreatedAt(now);
            level.setStatus(ACTIVE);
        }
        level.setName(form.getName());
        level.setDescription(form.getDescription());
        level.setRankOrder(form.getRankOrder());
        level.setUpdatedAt(now);
        levels.saveAndFlush(level);
    }

    @Override
    @Transactional
    public void setLevelActive(Long id, boolean active) {
        var level = requireLevel(id);
        if (!active && barbers.existsByBarberLevelIdAndStatus(id, ACTIVE)) {
            throw new CatalogValidationException("Cấp bậc đang được gán cho thợ đang hoạt động.");
        }
        level.setStatus(active ? ACTIVE : INACTIVE);
        level.setUpdatedAt(OffsetDateTime.now(clock));
        if (!active) {
            for (var price : prices.findByBarberLevelIdAndStatus(id, ACTIVE)) {
                price.setStatus(INACTIVE);
                price.setUpdatedAt(OffsetDateTime.now(clock));
            }
        }
    }

    @Override
    @Transactional
    public void saveSpecialty(Long id, SpecialtyForm form) {
        Specialty specialty = id == null ? new Specialty() : requireSpecialty(id);
        if (id == null ? specialties.existsByName(form.getName()) : specialties.existsByNameAndIdNot(form.getName(), id)) {
            throw new CatalogValidationException("Tên chuyên môn đã được sử dụng.");
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (id == null) {
            specialty.setCreatedAt(now);
            specialty.setStatus(ACTIVE);
        }
        specialty.setName(form.getName());
        specialty.setDescription(form.getDescription());
        specialty.setUpdatedAt(now);
        specialties.saveAndFlush(specialty);
    }

    @Override
    @Transactional
    public void setSpecialtyActive(Long id, boolean active) {
        var specialty = requireSpecialty(id);
        specialty.setStatus(active ? ACTIVE : INACTIVE);
        specialty.setUpdatedAt(OffsetDateTime.now(clock));
    }

    @Override
    @Transactional
    public void savePrice(ServiceLevelPriceForm form) {
        var service = pricing.lockServiceForRepricing(form.getServiceId(), null);
        if (!ACTIVE.equals(service.getStatus())) {
            throw new CatalogValidationException("Vui lòng chọn dịch vụ đang hoạt động.");
        }
        var level = requireLevel(form.getBarberLevelId());
        if (!ACTIVE.equals(level.getStatus())) {
            throw new CatalogValidationException("Vui lòng chọn cấp bậc đang hoạt động.");
        }
        var price = prices.findByServiceIdAndBarberLevelId(service.getId(), level.getId())
                .orElseGet(ServiceLevelPrice::new);
        var priceChanged = !ACTIVE.equals(price.getStatus()) || price.getPrice().compareTo(form.getPrice()) != 0;
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (price.getId() == null) {
            price.setCreatedAt(now);
            price.setService(service);
            price.setBarberLevel(level);
        }
        price.setPrice(form.getPrice());
        price.setStatus(ACTIVE);
        price.setUpdatedAt(now);
        prices.saveAndFlush(price);
        if (priceChanged) pricing.repriceUnpaidInvoices(service, level.getId());
    }

    @Override
    @Transactional
    public void deactivatePrice(Long id) {
        Long serviceId = prices.findServiceIdById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy mức giá."));
        var service = pricing.lockServiceForRepricing(serviceId, null);
        var price = prices.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy mức giá."));
        if (!ACTIVE.equals(price.getStatus())) return;
        Long levelId = price.getBarberLevel().getId();
        requireLevel(levelId);
        price.setStatus(INACTIVE);
        price.setUpdatedAt(OffsetDateTime.now(clock));
        prices.flush();
        pricing.repriceUnpaidInvoices(service, levelId);
    }

    private BarberLevel requireLevel(Long id) {
        return levels.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy cấp bậc."));
    }

    private Specialty requireSpecialty(Long id) {
        return specialties.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chuyên môn."));
    }
}
