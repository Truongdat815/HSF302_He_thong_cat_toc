package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.BarberPortfolio;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BarberPortfolioRepository extends JpaRepository<BarberPortfolio, Long> {
    List<BarberPortfolio> findByBarberIdAndStatusOrderBySortOrderAscIdAsc(Long barberId, String status);

    List<BarberPortfolio> findByBarberIdOrderBySortOrderAscIdAsc(Long barberId);

    @EntityGraph(attributePaths = {"barber", "barber.account", "barber.branch"})
    List<BarberPortfolio> findAllByOrderByCreatedAtDescIdDesc();

    @EntityGraph(attributePaths = {"barber", "barber.account", "barber.branch"})
    List<BarberPortfolio> findByStatusOrderByCreatedAtDescIdDesc(String status);

    long countByStatus(String status);
}
