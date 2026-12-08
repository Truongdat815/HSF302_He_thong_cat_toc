package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import com.BarbershopAppointmentBooking.mvc.entity.CustomerTier;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
public class CustomerDto {
    /** Shared primary key of the profile and its account. */
    private Long id;
    private Long favoriteBarberId;
    private Long customerTierId;
    private String defaultHairNote;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static CustomerDto convertToDto(Customer entity) {
        if (entity == null) {
            return null;
        }

        CustomerDto dto = new CustomerDto();
        dto.id = entity.getId();
        if (dto.id == null && entity.getAccount() != null) {
            dto.id = entity.getAccount().getId();
        }
        dto.favoriteBarberId = entity.getFavoriteBarber() == null ? null : entity.getFavoriteBarber().getId();
        dto.customerTierId = entity.getCustomerTier() == null ? null : entity.getCustomerTier().getId();
        dto.defaultHairNote = entity.getDefaultHairNote();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public Customer convertToEntity(EntityManager entityManager) {
        Customer entity = new Customer();
        entity.setId(id);
        entity.setAccount(DtoReferences.reference(entityManager, Account.class, id));
        entity.setFavoriteBarber(DtoReferences.reference(entityManager, Barber.class, favoriteBarberId));
        entity.setCustomerTier(DtoReferences.reference(entityManager, CustomerTier.class, customerTierId));
        entity.setDefaultHairNote(defaultHairNote);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
