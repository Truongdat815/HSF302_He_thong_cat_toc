package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface BarberRepository extends JpaRepository<Barber, Long> {
    @EntityGraph(attributePaths = {"account", "branch", "barberLevel"})
    List<Barber> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = {"account", "branch", "barberLevel"})
    List<Barber> findByStatusAndBranchStatusAndAccountStatusOrderByIdAsc(String status, String branchStatus, String accountStatus);

    boolean existsByBarberLevelIdAndStatus(Long barberLevelId, String status);

    @EntityGraph(attributePaths = {"account", "branch", "barberLevel"})
    List<Barber> findByBranchIdAndStatusOrderByIdAsc(Long branchId, String status);

    @EntityGraph(attributePaths = {"account", "branch", "barberLevel"})
    List<Barber> findByStatusOrderByIdAsc(String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Barber b WHERE b.id IN :ids ORDER BY b.id ASC")
    List<Barber> findAllByIdInOrderByIdAscForUpdate(@Param("ids") Collection<Long> ids);

    @Query("select b.branch.id from Barber b where b.id = :id")
    Optional<Long> findBranchId(Long id);

    @EntityGraph(attributePaths = {"account", "branch", "barberLevel"})
    @Query("from Barber b where b.branch.id=:id order by b.id")
    List<Barber> findByBranchIdOrderByIdAsc(@Param("id") Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Barber b where b.id = :id")
    Optional<Barber> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select b from Barber b join fetch b.account where b.branch.id=:branch or exists
            (select 1 from BarberCommission c where c.barber=b and c.line.appointment.branch.id=:branch)
            order by b.account.fullName,b.id
            """)
    List<Barber> payrollRoster(Long branch);
}
