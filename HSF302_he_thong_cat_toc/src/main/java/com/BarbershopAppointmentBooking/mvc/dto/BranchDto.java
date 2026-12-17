package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
public class BranchDto {
    private Long id;
    private String payrollShiftTiers;
    private java.time.LocalDate payrollChangeMonth;
    private Short payrollNextClosingDay;
    private Short payrollClosingDay = 25;
    private String name;
    private String address;
    private String phone;
    private String email;
    private String timezone;
    private Integer cancellationNoticeMinutes;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static BranchDto convertToDto(Branch entity) {
        if (entity == null) {
            return null;
        }

        BranchDto dto = new BranchDto();
        dto.id = entity.getId();
        dto.name = entity.getName();
        dto.address = entity.getAddress();
        dto.phone = entity.getPhone();
        dto.email = entity.getEmail();
        dto.timezone = entity.getTimezone();
        dto.cancellationNoticeMinutes = entity.getCancellationNoticeMinutes();
        dto.status = entity.getStatus();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        dto.payrollClosingDay = entity.getPayrollClosingDay();
        dto.payrollNextClosingDay = entity.getPayrollNextClosingDay();
        dto.payrollChangeMonth = entity.getPayrollChangeMonth();
        dto.payrollShiftTiers = entity.getPayrollShiftTiers();
        return dto;
    }

    public Branch convertToEntity() {
        Branch entity = new Branch();
        entity.setId(id);
        entity.setName(name);
        entity.setAddress(address);
        entity.setPhone(phone);
        entity.setEmail(email);
        entity.setTimezone(timezone);
        entity.setCancellationNoticeMinutes(cancellationNoticeMinutes);
        entity.setStatus(status);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        entity.setPayrollClosingDay(payrollClosingDay);
        entity.setPayrollNextClosingDay(payrollNextClosingDay);
        entity.setPayrollChangeMonth(payrollChangeMonth);
        entity.setPayrollShiftTiers(payrollShiftTiers);
        return entity;
    }
}
