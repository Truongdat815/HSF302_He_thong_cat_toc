package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BadgeRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BadgeRuleRepository extends JpaRepository<BadgeRule, Long> {
    List<BadgeRule> findAllByOrderByRankOrderAscIdAsc();

    List<BadgeRule> findByStatusOrderByRankOrderAscIdAsc(String status);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    boolean existsByRankOrder(Integer rankOrder);

    boolean existsByRankOrderAndIdNot(Integer rankOrder, Long id);
}
