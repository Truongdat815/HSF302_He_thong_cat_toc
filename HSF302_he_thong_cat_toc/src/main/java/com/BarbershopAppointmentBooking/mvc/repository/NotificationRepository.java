package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.Notification;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByAppointmentScheduleIdAndStatus(Long appointmentScheduleId, String status);

    boolean existsByIdempotencyKey(String idempotencyKey);

    Optional<Notification> findByIdempotencyKey(String idempotencyKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select n from Notification n
            where n.status = 'PENDING'
              and n.scheduledAt <= :now
              and n.attemptCount < :maxAttempts
            order by n.scheduledAt asc, n.id asc
            """)
    List<Notification> findDuePendingForUpdate(@Param("now") OffsetDateTime now,
                                               @Param("maxAttempts") int maxAttempts);

    @Query("""
            select n from Notification n
            join fetch n.appointmentSchedule s
            join fetch s.appointmentService aps
            join fetch aps.appointment a
            order by n.createdAt desc, n.id desc
            """)
    List<Notification> findAllWithContextOrderByCreatedAtDesc();

    long countByStatus(String status);
}
