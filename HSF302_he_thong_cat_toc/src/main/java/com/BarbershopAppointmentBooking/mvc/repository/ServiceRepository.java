package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.Service;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ServiceRepository extends JpaRepository<Service, Long> {
    List<Service> findByBranchIdAndStatusOrderByIdAsc(Long branchId, String status);

    List<Service> findByStatusOrderByIdAsc(String status);

    @Query("select s.branch.id from Service s where s.id = :id")
    Optional<Long> findBranchId(Long id);

    boolean existsByServiceCategoryIdAndStatus(Long serviceCategoryId, String status);
    boolean existsByComboItemsId(Long childServiceId);

    @EntityGraph(attributePaths = {"branch", "serviceCategory", "comboItems"})
    List<Service> findByBranchIdOrderByNameAscIdAsc(Long branchId);

    @Query("""
            from Service s where s.branch.id = :branchId and s.branch.status = 'ACTIVE'
              and s.status = 'ACTIVE' and s.serviceCategory.status = 'ACTIVE' order by s.name, s.id
            """)
    List<Service> findAssignableInBranch(Long branchId);

    @EntityGraph(attributePaths = {"branch", "serviceCategory"})
    List<Service> findByStatusAndBranchStatusAndServiceCategoryStatusOrderByIdAsc(
            String status, String branchStatus, String categoryStatus);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Service s where s.id = :id")
    Optional<Service> findByIdForUpdate(@Param("id") Long id);
}
