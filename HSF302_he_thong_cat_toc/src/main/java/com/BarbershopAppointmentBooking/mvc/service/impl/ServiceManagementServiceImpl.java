package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.ServiceDto;
import com.BarbershopAppointmentBooking.mvc.dto.ServiceStageDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.ComboForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceStageForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminServiceViews.ComboStages;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminServiceViews.Option;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminServiceViews.Row;
import com.BarbershopAppointmentBooking.mvc.entity.Service;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceCategory;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.*;
import com.BarbershopAppointmentBooking.mvc.service.PricingService;
import com.BarbershopAppointmentBooking.mvc.service.ServiceManagementService;
import com.BarbershopAppointmentBooking.mvc.utils.CatalogFormatter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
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
                .map(service -> {
                    var serviceStages = groupedStages.getOrDefault(service.getId(), List.of());
                    List<Service> components = Boolean.TRUE.equals(service.getIsCombo()) ? service.getComboItems() : List.of();
                    var regularPrice = components.stream().map(Service::getBasePrice)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    boolean available = isAvailableComponent(service) && !serviceStages.isEmpty();
                    return new Row(ServiceDto.convertToDto(service), service.getServiceCategory().getName(),
                            service.getBranch().getName(), serviceStages,
                            components.stream().map(Service::getName).toList(), regularPrice, available);
                })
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
        populateForm(form, service);
        return form;
    }

    @Override
    public ComboForm getComboEditForm(Long id) {
        var service = services.findById(id).orElseThrow(ServiceManagementServiceImpl::serviceNotFound);
        if (!Boolean.TRUE.equals(service.getIsCombo())) {
            throw serviceNotFound();
        }
        ComboForm form = new ComboForm();
        populateForm(form, ServiceDto.convertToDto(service));
        form.setServiceIds(service.getComboItems().stream().map(Service::getId).toList());
        return form;
    }

    @Override
    public ComboStages getComboStages(Long id) {
        var combo = services.findById(id).orElseThrow(ServiceManagementServiceImpl::serviceNotFound);
        if (!Boolean.TRUE.equals(combo.getIsCombo())) {
            throw serviceNotFound();
        }

        var componentIds = combo.getComboItems().stream().map(Service::getId).toList();
        var savedStages = stages.findByServiceIdOrderBySequenceOrderAsc(id);
        long duration = savedStages.stream().mapToLong(ServiceStage::getEstimatedDurationMinutes).sum();
        long gaps = savedStages.stream().skip(1).mapToLong(ServiceStage::getMinimumGapMinutes).sum();
        boolean changed = false;
        if (!componentIds.isEmpty()) {
            var sourceStages = componentIds.stream()
                    .flatMap(componentId -> stages.findByServiceIdOrderBySequenceOrderAsc(componentId).stream())
                    .map(StageDefinition::from).toList();
            changed = !sourceStages.equals(savedStages.stream().map(StageDefinition::from).toList());
        }
        return new ComboStages(combo.getBranch().getId(), componentIds, duration, duration + gaps,
                changed, changed && !hasStageHistory(id, savedStages));
    }

    @Override
    public boolean hasComboComponents(Long id) {
        return !services.findById(id).orElseThrow(ServiceManagementServiceImpl::serviceNotFound).getComboItems().isEmpty();
    }

    private void populateForm(ServiceForm form, ServiceDto service) {
        form.setName(service.getName());
        form.setDescription(service.getDescription());
        form.setBranchId(service.getBranchId());
        form.setServiceCategoryId(service.getServiceCategoryId());
        form.setBasePrice(CatalogFormatter.formAmount(service.getBasePrice()));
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
        form.setCommissionBaseAmount(CatalogFormatter.formAmount(stage.getCommissionBaseAmount()));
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
        service.setIsCombo(false);
        service.setCreatedAt(OffsetDateTime.now(clock));
        applyForm(service, form);
        return services.saveAndFlush(service).getId();
    }

    @Override
    @Transactional
    public void update(Long id, ServiceForm form) {
        var service = pricing.lockServiceForRepricing(id, form.getBranchId());
        if (!service.getBranch().getId().equals(form.getBranchId())) {
            if (ACTIVE.equals(service.getStatus())) {
                requireActiveBranch(form.getBranchId());
            }
            if (Boolean.TRUE.equals(service.getIsCombo())) {
                throw new CatalogValidationException("Hãy chọn lại dịch vụ trong gói Combo khi đổi chi nhánh.");
            }
            if (services.existsByComboItemsId(id)) {
                throw new CatalogValidationException("Dịch vụ đang thuộc một gói Combo nên không thể đổi chi nhánh.");
            }
        }
        var oldPrice = service.getBasePrice();
        applyForm(service, form);
        services.flush();
        if (oldPrice.compareTo(service.getBasePrice()) != 0) pricing.repriceUnpaidInvoices(service, null);
    }

    @Override
    @Transactional
    public Long createCombo(ComboForm form) {
        branches.findByIdForUpdate(form.getBranchId())
                .orElseThrow(() -> new CatalogValidationException("Chi nhánh không tồn tại."));
        var components = loadComponents(form.getBranchId(), form.getServiceIds());
        OffsetDateTime now = OffsetDateTime.now(clock);
        Service combo = new Service();
        combo.setStatus(INACTIVE);
        combo.setIsCombo(true);
        combo.setCreatedAt(now);
        applyForm(combo, form);
        services.saveAndFlush(combo);
        combo.getComboItems().addAll(components.services());
        stages.saveAllAndFlush(copyStages(combo, components.stages(), now));
        return combo.getId();
    }

    @Override
    @Transactional
    public void updateCombo(Long id, ComboForm form) {
        var combo = pricing.lockServiceForRepricing(id, form.getBranchId());
        if (!Boolean.TRUE.equals(combo.getIsCombo())) {
            throw serviceNotFound();
        }
        var oldComponentIds = combo.getComboItems().stream().map(Service::getId).toList();
        boolean branchChanged = !combo.getBranch().getId().equals(form.getBranchId());
        if (branchChanged && ACTIVE.equals(combo.getStatus())) {
            requireActiveBranch(form.getBranchId());
        }
        // Checkbox submission order can differ from the saved order of an unchanged selection.
        boolean componentsChanged = form.getServiceIds().size() != oldComponentIds.size()
                || !new TreeSet<>(form.getServiceIds()).equals(new TreeSet<>(oldComponentIds));
        var oldPrice = combo.getBasePrice();
        boolean selectionChanged = branchChanged || componentsChanged;
        if (selectionChanged || form.isRefreshStages()) {
            var existingStages = stages.findByServiceIdOrderBySequenceOrderAsc(id);
            if (hasStageHistory(id, existingStages)) {
                throw new CatalogValidationException(
                        "Combo đã có lịch hẹn hoặc tỷ lệ hoa hồng. Bạn vẫn có thể sửa thông tin và giá của gói.");
            }
            var selectedIds = selectionChanged ? form.getServiceIds() : oldComponentIds;
            var components = loadComponents(form.getBranchId(), selectedIds);
            applyForm(combo, form);
            stages.deleteAll(existingStages);
            if (selectionChanged) {
                combo.getComboItems().clear();
            }
            stages.flush();
            if (selectionChanged) {
                combo.getComboItems().addAll(components.services());
            }
            stages.saveAllAndFlush(copyStages(combo, components.stages(), OffsetDateTime.now(clock)));
        } else {
            applyForm(combo, form);
            services.flush();
        }
        if (oldPrice.compareTo(combo.getBasePrice()) != 0) pricing.repriceUnpaidInvoices(combo, null);
    }

    private boolean hasStageHistory(Long serviceId, List<ServiceStage> currentStages) {
        return currentStages.stream().anyMatch(stage -> appointments.existsByServiceStageId(stage.getId()))
                || stages.hasPayrollRates(serviceId);
    }

    private ComboComponents loadComponents(Long branchId, List<Long> selectedIds) {
        var ids = new TreeSet<>(selectedIds);
        if (ids.size() < 2 || ids.size() != selectedIds.size()) {
            throw new CatalogValidationException("Vui lòng chọn ít nhất 2 dịch vụ lẻ khác nhau.");
        }
        var locked = new HashMap<Long, Service>();
        for (Long id : ids) {
            var child = services.findByIdForUpdate(id)
                    .orElseThrow(() -> new CatalogValidationException("Dịch vụ đã chọn không tồn tại."));
            if (!child.getBranch().getId().equals(branchId) || !isAvailableComponent(child)) {
                throw new CatalogValidationException("Chỉ chọn dịch vụ lẻ đang hoạt động thuộc chi nhánh đã chọn.");
            }
            locked.put(id, child);
        }
        var componentServices = new ArrayList<Service>();
        var componentStages = new ArrayList<ServiceStage>();
        for (Long id : selectedIds) {
            var childStages = stages.findByServiceIdOrderBySequenceOrderAsc(id);
            if (childStages.isEmpty()) {
                throw new CatalogValidationException("Mỗi dịch vụ trong Combo phải có ít nhất một công đoạn.");
            }
            componentServices.add(locked.get(id));
            componentStages.addAll(childStages);
        }
        return new ComboComponents(componentServices, componentStages);
    }

    private boolean isAvailableComponent(Service service) {
        return !Boolean.TRUE.equals(service.getIsCombo()) && ACTIVE.equals(service.getStatus())
                && ACTIVE.equals(service.getServiceCategory().getStatus());
    }

    private List<ServiceStage> copyStages(Service combo, List<ServiceStage> originals, OffsetDateTime now) {
        var copies = new ArrayList<ServiceStage>();
        int sequence = 1;
        for (var original : originals) {
            ServiceStage stage = new ServiceStage();
            stage.setService(combo);
            stage.setName(original.getName());
            stage.setDescription(original.getDescription());
            stage.setSequenceOrder(sequence++);
            stage.setEstimatedDurationMinutes(original.getEstimatedDurationMinutes());
            stage.setMinimumGapMinutes(original.getMinimumGapMinutes());
            stage.setIsRequired(original.getIsRequired());
            stage.setRestrictBarbers(original.getRestrictBarbers());
            stage.getEligibleBarbers().addAll(original.getEligibleBarbers());
            stage.setCreatedAt(now);
            stage.setUpdatedAt(now);
            copies.add(stage);
        }
        return copies;
    }

    private record ComboComponents(List<Service> services, List<ServiceStage> stages) {}

    private record StageDefinition(String name, String description, int duration, int gap,
                                   boolean required, boolean restricted, Set<Long> barberIds) {
        private static StageDefinition from(ServiceStage stage) {
            boolean restricted = Boolean.TRUE.equals(stage.getRestrictBarbers());
            Set<Long> barberIds = restricted ? stage.getEligibleBarbers().stream()
                    .map(barber -> barber.getId()).collect(Collectors.toSet()) : Set.of();
            return new StageDefinition(stage.getName(), stage.getDescription(), stage.getEstimatedDurationMinutes(),
                    stage.getMinimumGapMinutes(), Boolean.TRUE.equals(stage.getIsRequired()), restricted, barberIds);
        }
    }

    @Override
    @Transactional
    public void setActive(Long id, boolean active) {
        Service service = active ? pricing.lockServiceForRepricing(id, null) : lockService(id);
        if (active) {
            requireActiveBranch(service.getBranch().getId());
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
        requireManualStages(service);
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
        requireManualStages(service);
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

    private void requireManualStages(Service service) {
        if (!service.getComboItems().isEmpty()) {
            throw new CatalogValidationException("Hãy sửa danh sách dịch vụ trong gói Combo để thay đổi công đoạn.");
        }
    }

    private void applyForm(Service service, ServiceForm form) {
        var branch = branches.findById(form.getBranchId())
                .orElseThrow(() -> new CatalogValidationException("Chi nhánh không tồn tại."));
        service.setBranch(branch);
        service.setServiceCategory(requireActiveCategory(form.getServiceCategoryId()));
        service.setName(form.getName());
        service.setDescription(form.getDescription());
        service.setBasePrice(form.getBasePrice());
        service.setUpdatedAt(OffsetDateTime.now(clock));
    }

    private void requireActiveBranch(Long id) {
        branches.findById(id).filter(branch -> ACTIVE.equals(branch.getStatus()))
                .orElseThrow(() -> new CatalogValidationException("Chi nhánh đang ngừng hoạt động. Hãy chọn chi nhánh khác hoặc mở lại chi nhánh."));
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
