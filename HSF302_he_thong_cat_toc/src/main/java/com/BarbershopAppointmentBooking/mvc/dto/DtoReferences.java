package com.BarbershopAppointmentBooking.mvc.dto;

import jakarta.persistence.EntityManager;

final class DtoReferences {
    private DtoReferences() {
    }

    static <T> T reference(EntityManager entityManager, Class<T> type, Long id) {
        return id == null ? null : entityManager.getReference(type, id);
    }
}
