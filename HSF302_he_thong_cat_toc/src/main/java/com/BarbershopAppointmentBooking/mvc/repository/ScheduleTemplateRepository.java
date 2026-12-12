package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.ScheduleTemplate;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ScheduleTemplateRepository extends JpaRepository<ScheduleTemplate, Long> {
    List<ScheduleTemplate> findByBarberIdAndStatusOrderByDayOfWeekAscStartsLocalAsc(Long barberId, String status);

    @Query("from ScheduleTemplate t where t.barber.branch.id=:id and t.status='ACTIVE'")
    List<ScheduleTemplate> findActiveForBranch(@Param("id") Long id);

    @Query("from ScheduleTemplate t where t.barber.id=:id order by t.effectiveFrom desc,t.dayOfWeek,t.startsLocal")
    List<ScheduleTemplate> findHistoryByBarber(@Param("id") Long id);

    @Query("from ScheduleTemplate t where t.barber.id=:id and t.status='ACTIVE' and t.effectiveFrom<=:to and (t.effectiveTo is null or t.effectiveTo>=:from) order by t.startsLocal")
    List<ScheduleTemplate> findActiveInRange(@Param("id") Long id, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
