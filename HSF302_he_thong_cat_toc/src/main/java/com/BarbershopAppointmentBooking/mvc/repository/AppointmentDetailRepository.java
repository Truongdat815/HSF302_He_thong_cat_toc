package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AppointmentDetailRepository extends JpaRepository<AppointmentDetail, Long> {
    boolean existsByBarberIdAndEndsAtAfterAndStatusIn(Long barberId, java.time.OffsetDateTime now,
                                                    java.util.Collection<String> statuses);
    List<AppointmentDetail> findByAppointmentScheduleIdOrderByStartsAtAsc(Long appointmentScheduleId);

    List<AppointmentDetail> findByAppointmentScheduleAppointmentServiceAppointmentIdOrderByStartsAtAsc(Long appointmentId);

    List<AppointmentDetail> findByBarberIdOrderByStartsAtAsc(Long barberId);
}
