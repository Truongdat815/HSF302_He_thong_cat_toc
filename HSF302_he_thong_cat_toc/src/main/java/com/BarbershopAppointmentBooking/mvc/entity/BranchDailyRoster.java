package com.BarbershopAppointmentBooking.mvc.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "branch_daily_roster", schema = "barbershop",
        uniqueConstraints = @UniqueConstraint(name = "uq_branch_daily_roster", columnNames = {"branch_id", "roster_date"}),
        check = @CheckConstraint(name = "ck_branch_daily_roster_distinct", constraint = "first_barber_id <> second_barber_id"))
public class BranchDailyRoster {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "branch_daily_roster_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Column(name = "roster_date", nullable = false)
    private LocalDate date;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "first_barber_id", nullable = false)
    private Barber firstBarber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "second_barber_id", nullable = false)
    private Barber secondBarber;

    public boolean includes(Long barberId) {
        return barberId.equals(firstBarber.getId()) || barberId.equals(secondBarber.getId());
    }
}
