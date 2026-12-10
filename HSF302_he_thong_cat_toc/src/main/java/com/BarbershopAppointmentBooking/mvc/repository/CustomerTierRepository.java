package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.CustomerTier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CustomerTierRepository extends JpaRepository<CustomerTier, Long> {

    /** Hạng đang dùng xếp trước, sau đó theo tên. */
    @Query("select t from CustomerTier t order by case when upper(t.status) = 'ACTIVE' then 0 else 1 end, t.name, t.id")
    List<CustomerTier> findAllForAdmin();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    /** Số khách theo từng hạng: mỗi phần tử là [tierId, count]. */
    @Query("select c.customerTier.id, count(c) from Customer c where c.customerTier is not null group by c.customerTier.id")
    List<Object[]> countCustomersByTier();
}
