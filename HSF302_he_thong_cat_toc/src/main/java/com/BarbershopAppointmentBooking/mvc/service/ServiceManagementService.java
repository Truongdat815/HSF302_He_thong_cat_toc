package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.ServiceDto;
import com.BarbershopAppointmentBooking.mvc.dto.ServiceStageDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.ComboForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceStageForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminServiceViews.ComboStages;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminServiceViews.Option;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminServiceViews.Row;
import jakarta.validation.Valid;

import java.util.List;

public interface ServiceManagementService {
    List<Row> list();
    List<Option> branches();
    List<Option> categories();
    ServiceDto get(Long id);
    ServiceStageDto getStage(Long id, Long stageId);
    ServiceForm getEditForm(Long id);
    ComboForm getComboEditForm(Long id);
    ComboStages getComboStages(Long id);
    boolean hasComboComponents(Long id);
    ServiceStageForm getStageEditForm(Long id, Long stageId);
    List<Option> stageBarbers(Long serviceId);
    Long create(@Valid ServiceForm form);
    void update(Long id, @Valid ServiceForm form);
    Long createCombo(@Valid ComboForm form);
    void updateCombo(Long id, @Valid ComboForm form);
    void setActive(Long id, boolean active);
    void saveStage(Long id, Long stageId, @Valid ServiceStageForm form);
    void deleteStage(Long id, Long stageId);
}
