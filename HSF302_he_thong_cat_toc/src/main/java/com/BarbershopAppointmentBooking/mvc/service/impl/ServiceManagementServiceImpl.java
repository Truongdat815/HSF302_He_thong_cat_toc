package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.ServiceDto;
import com.BarbershopAppointmentBooking.mvc.dto.ServiceStageDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceStageForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminServiceViews.Option;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminServiceViews.Row;
import com.BarbershopAppointmentBooking.mvc.entity.Service;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceCategory;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.*;
import com.BarbershopAppointmentBooking.mvc.service.PricingService;
import com.BarbershopAppointmentBooking.mvc.service.ServiceManagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
@Validated
@Transactional(readOnly = true)
public class ServiceManagementServiceImpl implements ServiceManagementService {
    private static final String ACTIVE = "ACTIVE";
    private static final String INACTIVE = "INACTIVE";

    private final ServiceRepository services;
    private final ServiceStageRepository stages;
    private final ServiceCategoryRepository categories;
    private final BranchRepository branches;
    private final AppointmentScheduleRepository appointments;
    private final PricingService pricing;
    private final Clock clock;

    @Override
    public List<Row> list() {
        var groupedStages = stages.findAllByOrderBySequenceOrderAsc().stream()
                .map(ServiceStageDto::convertToDto)
                .collect(Collectors.groupingBy(ServiceStageDto::getServiceId));
        return services.findAllByOrderByNameAscIdAsc().stream()
                .map(service -> new Row(ServiceDto.convertToDto(service), service.getServiceCategory().getName(),
                        service.getBranch().getName(), groupedStages.getOrDefault(service.getId(), List.of())))
                .toList();
    }

    @Override
    public List<Option> branches() {
        return branches.findAll().stream().map(branch -> new Option(branch.getId(), branch.getName())).toList();
    }

    @Override
    public List<Option> categories() {
        return categories.findByStatusOrderByNameAsc(ACTIVE).stream()
                .map(category -> new Option(category.getId(), category.getName())).toList();
    }

    @Override
    public ServiceDto get(Long id) {
        return ServiceDto.convertToDto(services.findById(id).orElseThrow(ServiceManagementServiceImpl::serviceNotFound));
    }

    @Override
    public ServiceStageDto getStage(Long id, Long stageId) {
        return ServiceStageDto.convertToDto(requireStage(id, stageId));
    }

    @Override
    public ServiceForm getEditForm(Long id) {
        ServiceDto service = get(id);
        ServiceForm form = new ServiceForm();
        form.setName(service.getName());
        form.setDescription(service.getDescription());
        form.setBranchId(service.getBranchId());
        form.setServiceCategoryId(service.getServiceCategoryId());
        var price = service.getBasePrice().stripTrailingZeros();
        form.setBasePrice(price.scale() < 0 ? price.setScale(0) : price);
        form.setCombo(Boolean.TRUE.equals(service.getIsCombo()));
        return form;
    }

    @Override
    public ServiceStageForm getStageEditForm(Long id, Long stageId) {
        var stage = requireStage(id, stageId);
        ServiceStageForm form = new ServiceStageForm();
        form.setName(stage.getName());
        form.setDescription(stage.getDescription());
        form.setSequenceOrder(stage.getSequenceOrder());
        form.setEstimatedDurationMinutes(stage.getEstimatedDurationMinutes());
        form.setMinimumGapMinutes(stage.getMinimumGapMinutes());
        form.setRequired(Boolean.TRUE.equals(stage.getIsRequired()));
        form.setRestrictBarbers(Boolean.TRUE.equals(stage.getRestrictBarbers()));
        form.setEligibleBarberIds(stage.getEligibleBarbers().stream().map(b -> b.getId()).collect(Collectors.toSet()));
        form.setCommissionBaseAmount(stage.getCommissionBaseAmount());
        return form;
    }

    @Override
    public List<Option> stageBarbers(Long serviceId) {
        return stages.findBarbersForService(serviceId).stream()
                .map(barber -> new Option(barber.getId(), barber.getAccount().getFullName())).toList();
    }

    @Override
    @Transactional
    public Long create(ServiceForm form) {
        Service service = new Service();
        service.setStatus(INACTIVE);
        service.setCreatedAt(OffsetDateTime.now(clock));
        applyForm(service, form);
        return services.saveAndFlush(service).getId();
    }

    @Override
    @Transactional
    public void update(Long id, ServiceForm form) {
        var service = pricing.lockServiceForRepricing(id, form.getBranchId());
        var oldPrice = service.getBasePrice();
        applyForm(service, form);
        services.flush();
        if (oldPrice.compareTo(service.getBasePrice()) != 0) pricing.repriceUnpaidInvoices(service, null);
    }

    @Override
    @Transactional
    public void setActive(Long id, boolean active) {
        Service service = lockService(id);
        if (active) {
            requireActiveCategory(service.getServiceCategory().getId());
            if (!stages.existsByServiceId(id)) {
                throw new CatalogValidationException("Dịch vụ cần ít nhất một công đoạn trước khi kích hoạt.");
            }
        }
        service.setStatus(active ? ACTIVE : INACTIVE);
        service.setUpdatedAt(OffsetDateTime.now(clock));
    }

    @Override
    @Transactional
    public void saveStage(Long id, Long stageId, ServiceStageForm form) {
        Service service = pricing.lockServiceForRepricing(id, null);
        OffsetDateTime now = OffsetDateTime.now(clock);
        ServiceStage stage = stageId == null ? new ServiceStage() : requireStage(id, stageId);
        var existing = stages.findByServiceIdAndSequenceOrder(id, form.getSequenceOrder());
        if (existing.isPresent() && !existing.get().getId().equals(stageId)) {
            throw new CatalogValidationException("Thứ tự công đoạn đã được sử dụng trong dịch vụ này.");
        }
        if (stageId == null) {
            stage.setService(service);
            stage.setCreatedAt(now);
        }
        stage.setName(form.getName());
        stage.setDescription(form.getDescription());
        stage.setSequenceOrder(form.getSequenceOrder());
        stage.setEstimatedDurationMinutes(form.getEstimatedDurationMinutes());
        stage.setMinimumGapMinutes(form.getMinimumGapMinutes());
        stage.setIsRequired(form.isRequired());
        stage.setRestrictBarbers(form.isRestrictBarbers());
        stage.setCommissionBaseAmount(form.getCommissionBaseAmount());
        stage.getEligibleBarbers().clear();
        if (form.isRestrictBarbers()) {
            var selected = stages.findBarbersForService(id).stream()
                    .filter(barber -> form.getEligibleBarberIds().contains(barber.getId())).toList();
            if (selected.size() != form.getEligibleBarberIds().size()) {
                throw new CatalogValidationException("Chỉ chọn thợ đã được gán dịch vụ ở chi nhánh này.");
            }
            stage.getEligibleBarbers().addAll(selected);
        }
        stage.setUpdatedAt(now);
        stages.saveAndFlush(stage);
        if (stage.getCommissionBaseAmount() != null) {
            appointments.fillMissingCommissionBase(stage.getId(), stage.getCommissionBaseAmount());
        }
    }

    @Override
    @Transactional
    public void deleteStage(Long id, Long stageId) {
        Service service = lockService(id);
        ServiceStage stage = requireStage(id, stageId);
        if (appointments.existsByServiceStageId(stageId)) {
            throw new CatalogValidationException("Công đoạn đã được lịch hẹn sử dụng và được giữ lại.");
        }
        if (ACTIVE.equals(service.getStatus()) && stages.countByServiceId(id) <= 1) {
            throw new CatalogValidationException("Dịch vụ đang hoạt động phải giữ ít nhất một công đoạn.");
        }
        stages.delete(stage);
        stages.flush();
    }

    private void applyForm(Service service, ServiceForm form) {
        var branch = branches.findById(form.getBranchId())
                .orElseThrow(() -> new CatalogValidationException("Chi nhánh không tồn tại."));
        service.setBranch(branch);
        service.setServiceCategory(requireActiveCategory(form.getServiceCategoryId()));
        service.setName(form.getName());
        service.setDescription(form.getDescription());
        service.setBasePrice(form.getBasePrice());
        service.setIsCombo(form.isCombo());
        service.setUpdatedAt(OffsetDateTime.now(clock));
    }

    private ServiceCategory requireActiveCategory(Long id) {
        return categories.findByIdForUpdate(id)
                .filter(item -> ACTIVE.equals(item.getStatus()))
                .orElseThrow(() -> new CatalogValidationException("Vui lòng chọn danh mục đang hoạt động."));
    }

    private Service lockService(Long id) {
        return services.findByIdForUpdate(id).orElseThrow(ServiceManagementServiceImpl::serviceNotFound);
    }

    private ServiceStage requireStage(Long id, Long stageId) {
        return stages.findByIdAndServiceId(stageId, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy công đoạn."));
    }

    private static ResponseStatusException serviceNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy dịch vụ.");
    }
}
