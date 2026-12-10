package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.Article;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ArticleRepository extends JpaRepository<Article, Long> {
    @EntityGraph(attributePaths = {"admin", "admin.account"})
    List<Article> findAllByOrderByUpdatedAtDescIdDesc();

    @EntityGraph(attributePaths = {"admin", "admin.account"})
    List<Article> findByStatusOrderByPublishedAtDescIdDesc(String status);

    @EntityGraph(attributePaths = {"admin", "admin.account"})
    Optional<Article> findBySlugAndStatus(String slug, String status);

    Optional<Article> findBySlug(String slug);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);
}
