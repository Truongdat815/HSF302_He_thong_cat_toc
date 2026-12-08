package com.BarbershopAppointmentBooking.mvc.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotNull;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@EqualsAndHashCode
@Embeddable
public class ArticleServiceId implements Serializable {
    private static final long serialVersionUID = 4999243366012539966L;
    @NotNull
    @Column(name = "article_id", nullable = false)
    private Long articleId;

    @NotNull
    @Column(name = "service_id", nullable = false)
    private Long serviceId;


}