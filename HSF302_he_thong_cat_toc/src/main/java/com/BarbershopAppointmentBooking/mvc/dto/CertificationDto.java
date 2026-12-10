package com.BarbershopAppointmentBooking.mvc.dto;

import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.Certification;
import jakarta.persistence.EntityManager;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Getter
@Setter
public class CertificationDto {
    private Long id;
    private Long barberId;
    private String name;
    private String issuer;
    private LocalDate issuedOn;
    private LocalDate expiresOn;
    private String certificateUrl;
    private String verificationStatus;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static CertificationDto convertToDto(Certification entity) {
        if (entity == null) {
            return null;
        }

        CertificationDto dto = new CertificationDto();
        dto.id = entity.getId();
        dto.barberId = entity.getBarber() == null ? null : entity.getBarber().getId();
        dto.name = entity.getName();
        dto.issuer = entity.getIssuer();
        dto.issuedOn = entity.getIssuedOn();
        dto.expiresOn = entity.getExpiresOn();
        dto.certificateUrl = entity.getCertificateUrl();
        dto.verificationStatus = entity.getVerificationStatus();
        dto.createdAt = entity.getCreatedAt();
        dto.updatedAt = entity.getUpdatedAt();
        return dto;
    }

    public Certification convertToEntity(EntityManager entityManager) {
        Certification entity = new Certification();
        entity.setId(id);
        entity.setBarber(DtoReferences.reference(entityManager, Barber.class, barberId));
        entity.setName(name);
        entity.setIssuer(issuer);
        entity.setIssuedOn(issuedOn);
        entity.setExpiresOn(expiresOn);
        entity.setCertificateUrl(certificateUrl);
        entity.setVerificationStatus(verificationStatus);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }
}
