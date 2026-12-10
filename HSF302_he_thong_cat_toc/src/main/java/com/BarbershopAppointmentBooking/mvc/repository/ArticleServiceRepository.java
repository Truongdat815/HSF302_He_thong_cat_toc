package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.ArticleService;
import com.BarbershopAppointmentBooking.mvc.entity.ArticleServiceId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ArticleServiceRepository extends JpaRepository<ArticleService, ArticleServiceId> {
    @EntityGraph(attributePaths = {"service", "service.branch", "service.serviceCategory"})
    List<ArticleService> findByIdArticleId(Long articleId);

    @EntityGraph(attributePaths = {"service", "service.branch", "service.serviceCategory"})
    List<ArticleService> findByIdArticleIdIn(Collection<Long> articleIds);

    List<ArticleService> findByIdServiceId(Long serviceId);

    void deleteByIdArticleId(Long articleId);
}
