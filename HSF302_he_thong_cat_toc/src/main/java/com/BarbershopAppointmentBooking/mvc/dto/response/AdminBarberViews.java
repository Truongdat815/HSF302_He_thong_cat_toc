package com.BarbershopAppointmentBooking.mvc.dto.response;

import com.BarbershopAppointmentBooking.mvc.dto.BarberDto;
import com.BarbershopAppointmentBooking.mvc.dto.BarberLevelDto;
import com.BarbershopAppointmentBooking.mvc.dto.ServiceLevelPriceDto;
import com.BarbershopAppointmentBooking.mvc.dto.SpecialtyDto;
import com.BarbershopAppointmentBooking.mvc.dto.response.CatalogViews.Option;

import java.util.List;

public final class AdminBarberViews {
    private AdminBarberViews() {}

    public record Row(BarberDto barber, String name, String phone, String branch, String level,
                      List<Option> specialties, List<Skill> services) {}
    public record Skill(Long id, String name, Long branchId) {}
    public record FormOptions(List<Option> branches, List<Option> levels, List<Option> specialties,
                              List<Skill> skills, List<Option> accounts) {}
    public record PriceRow(ServiceLevelPriceDto price, String service, String branch, String level) {}
    public record Settings(List<BarberLevelDto> levels, List<SpecialtyDto> specialties, List<PriceRow> prices) {}
}
