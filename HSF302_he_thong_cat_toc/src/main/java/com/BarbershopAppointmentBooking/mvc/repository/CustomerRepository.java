package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.dto.response.CustomerProfileViews;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findByAccountPhone(String phone);

    /** F31: danh sách khách cho Admin, lọc theo từ khóa (tên hoặc SĐT), hạng, trạng thái tài khoản. */
    @EntityGraph(attributePaths = {"account", "customerTier", "favoriteBarber", "favoriteBarber.account"})
    @Query(value = """
            select c from Customer c join c.account a left join c.customerTier t
            where (:keyword is null or lower(a.fullName) like :keyword or a.phone like :keyword)
              and (:tierId is null or t.id = :tierId)
              and (:status is null or upper(a.status) = :status)
            order by a.createdAt desc, c.id desc
            """,
            countQuery = """
            select count(c) from Customer c join c.account a left join c.customerTier t
            where (:keyword is null or lower(a.fullName) like :keyword or a.phone like :keyword)
              and (:tierId is null or t.id = :tierId)
              and (:status is null or upper(a.status) = :status)
            """)
    Page<Customer> searchForAdmin(@Param("keyword") String keyword, @Param("tierId") Long tierId,
                                  @Param("status") String status, Pageable pageable);

    /** F04: nạp sẵn account, thợ yêu thích và hạng để hiển thị hồ sơ. */
    @EntityGraph(attributePaths = {"account", "favoriteBarber", "favoriteBarber.account", "customerTier"})
    @Query("select c from Customer c where c.id = :id")
    Optional<Customer> findProfileById(@Param("id") Long id);

    /** F04: danh sách thợ đang làm để khách chọn thợ yêu thích. */
    @Query("""
            select new com.BarbershopAppointmentBooking.mvc.dto.response.CustomerProfileViews$BarberOption(
                b.id, a.fullName, br.name)
            from Barber b join b.account a join b.branch br
            where upper(b.status) = 'ACTIVE'
            order by a.fullName, b.id
            """)
    List<CustomerProfileViews.BarberOption> findActiveBarberOptions();

    /** Số lịch hẹn đã hoàn thành của khách ("Lần ghé tiệm"). */
    @Query("select count(ap) from Appointment ap where ap.customer.id = :customerId and upper(ap.status) = 'COMPLETED'")
    long countCompletedAppointments(@Param("customerId") Long customerId);

    /** Số lịch hẹn sắp tới, cùng nhóm trạng thái mà trang lịch hẹn của TV4 coi là "sắp tới". */
    @Query("""
            select count(ap) from Appointment ap where ap.customer.id = :customerId
                and upper(ap.status) in ('PENDING', 'CONFIRMED', 'CHECKED_IN', 'IN_PROGRESS')
            """)
    long countUpcomingAppointments(@Param("customerId") Long customerId);
}
