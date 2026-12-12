package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AppointmentScheduleRepository extends JpaRepository<AppointmentSchedule, Long> {
    @Modifying
    @Query("update AppointmentSchedule s set s.commissionBaseAmount=:amount where s.serviceStage.id=:stageId and s.commissionBaseAmount is null")
    int fillMissingCommissionBase(Long stageId, java.math.BigDecimal amount);
    boolean existsByServiceStageId(Long serviceStageId);
    List<AppointmentSchedule> findByAppointmentServiceIdOrderByStartsAtAsc(Long appointmentServiceId);

    List<AppointmentSchedule> findByAppointmentServiceAppointmentIdOrderByStartsAtAsc(Long appointmentId);
}
