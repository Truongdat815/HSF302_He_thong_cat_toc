package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.Account;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountRepository extends JpaRepository<Account, Long> {
    // TV1: đăng nhập, đăng ký theo số điện thoại đã chuẩn hóa.
    Optional<Account> findByPhone(String phone);

    boolean existsByPhone(String phone);

    boolean existsByPhoneAndIdNot(String phone, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id = :id")
    Optional<Account> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select a from Account a where a.status = 'ACTIVE'
                and not exists (select b.id from Barber b where b.id = a.id)
                and not exists (select c.id from Customer c where c.id = a.id)
                and not exists (select d.id from Admin d where d.id = a.id)
            order by a.fullName, a.id
            """)
    List<Account> findAvailableBarberAccounts();

    @Query("""
            select count(a) > 0 from Account a where a.id = :id and (
                exists (select c.id from Customer c where c.id = a.id)
                or exists (select d.id from Admin d where d.id = a.id))
            """)
    boolean hasAnotherRole(@Param("id") Long id);

    @Query("from Account a where a.status='ACTIVE'")
    List<Account> findActiveForSchedule();
}
