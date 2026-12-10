package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.*;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;
import java.time.*;

@Getter @Setter
public class BranchOpeningHourDto {
    private Long id;
    private Long branchId;
    private Integer dayOfWeek;
    private LocalTime opensAt;
    private LocalTime closesAt;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private String status;
    private OffsetDateTime createdAt;

    public static BranchOpeningHourDto convertToDto(BranchOpeningHour entity) {
        var dto=new BranchOpeningHourDto();
        dto.setStatus(entity.getStatus()); dto.setId(entity.getId()); dto.setBranchId(entity.getBranch().getId()); dto.setDayOfWeek(entity.getDayOfWeek());
        dto.setOpensAt(entity.getOpensAt()); dto.setClosesAt(entity.getClosesAt());
        dto.setEffectiveFrom(entity.getEffectiveFrom()); dto.setEffectiveTo(entity.getEffectiveTo()); dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }
    public BranchOpeningHour convertToEntity(EntityManager em) {
        var entity=new BranchOpeningHour();
        entity.setStatus(status); entity.setId(id); entity.setBranch(em.getReference(Branch.class,branchId)); entity.setDayOfWeek(dayOfWeek);
        entity.setOpensAt(opensAt); entity.setClosesAt(closesAt);
        entity.setEffectiveFrom(effectiveFrom); entity.setEffectiveTo(effectiveTo); entity.setCreatedAt(createdAt);
        return entity;
    }
}
