package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.CertificationDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.BarberForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.CertificationForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminBarberViews.FormOptions;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminBarberViews.Row;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminBarberViews.Skill;
import com.BarbershopAppointmentBooking.mvc.dto.response.CatalogViews.Option;
import jakarta.validation.Valid;

import java.util.List;

public interface AdminBarberService {
    List<Row> list(String query);
    Row get(Long id);
    BarberForm getEditForm(Long id);
    FormOptions getFormOptions(Long id);
    List<Option> accounts();
    List<Option> specialties();
    List<Skill> skills();
    void create(@Valid BarberForm form);
    void update(Long id, @Valid BarberForm form);
    void setActive(Long id, boolean active);
    List<CertificationDto> certifications(Long id);
    CertificationForm getCertificationEditForm(Long id, Long certificationId);
    void addCertification(Long id, @Valid CertificationForm form);
    void updateCertification(Long id, Long certificationId, @Valid CertificationForm form);
    void deleteCertification(Long id, Long certificationId);
    void decideCertification(Long id, Long certificationId, boolean approve);
}
