package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.Notification;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    String ADMIN_FILTERS = """
            where (:status = '' or upper(n.status) = :status)
              and (:channel = '' or upper(n.channel) = :channel)
              and (:type = '' or upper(n.type) = :type)
              and (:keyword = ''
                or locate(:keyword, cast(n.id as string)) > 0
                or locate(:keyword, lower(a.appointmentCode)) > 0
                or locate(:keyword, lower(a.contactName)) > 0
                or locate(:keyword, lower(n.destination)) > 0
                or locate(:keyword, lower(n.idempotencyKey)) > 0
                or locate(:keyword, lower(n.providerReference)) > 0
                or locate(:keyword, lower(cast(n.payload as string))) > 0)
            """;

    @Query(value = """
            select n from Notification n
            join fetch n.appointmentSchedule s
            join fetch s.appointmentService aps
            join fetch aps.appointment a
            """ + ADMIN_FILTERS + " order by n.createdAt desc, n.id desc",
            countQuery = """
            select count(n) from Notification n
            join n.appointmentSchedule s
            join s.appointmentService aps
            join aps.appointment a
            """ + ADMIN_FILTERS)
    Page<Notification> findAdminPage(@Param("status") String status,
                                     @Param("channel") String channel,
                                     @Param("type") String type,
                                     @Param("keyword") String keyword,
                                     Pageable pageable);

    long countByStatus(String status);
}
