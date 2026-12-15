package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.ServiceStageDto;
import com.BarbershopAppointmentBooking.mvc.dto.response.CatalogViews.*;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BarberService;
import com.BarbershopAppointmentBooking.mvc.entity.BarberSpecialty;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceLevelPrice;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.BarbershopAppointmentBooking.mvc.repository.*;
import com.BarbershopAppointmentBooking.mvc.service.CatalogService;
import com.BarbershopAppointmentBooking.mvc.service.ReviewQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogServiceImpl implements CatalogService {
    private static final String ACTIVE = "ACTIVE";
    private final ServiceRepository services;
    private final ServiceStageRepository stages;
    private final ServiceLevelPriceRepository prices;
    private final BarberRepository barbers;
    private final BarberSpecialtyRepository specialties;
    private final BarberServiceRepository skills;
    private final BranchRepository branches;
    private final ServiceCategoryRepository categories;
    private final BarberLevelRepository levels;
    private final CatalogTrendRepository trends;
    private final ReviewQueryService reviews;
    private final CatalogReviewRepository catalogReviews;
    private final Clock clock;

    @Override
    public Home home() {
        List<ServiceCard> serviceCards = serviceCards(activeServices(), null, null);
        List<BarberCard> barberCards = barberCards(activeBarbers()).stream()
                .sorted(barberOrder(null).thenComparing(BarberCard::id))
                .toList();

        long reviewCount = 0;
        BigDecimal totalRating = BigDecimal.ZERO;
        for (BarberCard barber : barberCards) {
            reviewCount += barber.rating().count();
            totalRating = totalRating.add(barber.rating().total());
        }
        BigDecimal averageRating = new Rating(totalRating, reviewCount).displayAverage();

        return new Home(serviceCards, barberCards, serviceCards.stream().limit(3).toList(),
                barberCards.stream().limit(4).toList(), reviewCount, averageRating);
    }

    @Override
    public List<LocalDate> bookingDates() {
        LocalDate today = LocalDate.now(clock.withZone(ZoneId.of("Asia/Ho_Chi_Minh")));
        return today.datesUntil(today.plusDays(5)).toList();
    }

    @Override
    public List<ServiceStageDto> getActiveStages(Long serviceId) {
        return services.findById(serviceId)
                .filter(service -> ACTIVE.equals(service.getStatus()))
                .map(service -> stages.findByServiceIdOrderBySequenceOrderAsc(serviceId).stream()
                        .map(ServiceStageDto::convertToDto).toList())
                .orElseGet(List::of);
    }

    @Override
    public BarberCard getBarberProfile(Long barberId) {
        return barberCards(activeBarbers().stream().filter(barber -> barber.getId().equals(barberId)).toList())
                .stream().findFirst().orElse(null);
    }

    @Override
    public Page<ServiceCard> findServices(Long branchId, Long categoryId, Long levelId, String query, String sort, int page) {
        var matches = activeServices().stream()
                .filter(service -> branchId == null || branchId.equals(service.getBranch().getId()))
                .filter(service -> categoryId == null || categoryId.equals(service.getServiceCategory().getId()))
                .filter(service -> contains(query, service.getName(), service.getDescription(), service.getServiceCategory().getName()))
                .toList();
        return paginate(serviceCards(matches, levelId, sort), page, 6);
    }

    private List<ServiceCard> serviceCards(List<com.BarbershopAppointmentBooking.mvc.entity.Service> matches,
                                           Long levelId, String sort) {
        if (matches.isEmpty()) {
            return List.of();
        }
        var priceOverrides = levelPrices(levelId);
        var durations = stages.findByServiceIdInOrderBySequenceOrderAsc(matches.stream().map(
                        com.BarbershopAppointmentBooking.mvc.entity.Service::getId).toList()).stream()
                .collect(Collectors.groupingBy(stage -> stage.getService().getId(),
                        Collectors.summingLong(ServiceStage::getEstimatedDurationMinutes)));
        OffsetDateTime now = OffsetDateTime.now(clock);
        var popularity = counts(trends.services(now.minusDays(30), now));
        return matches.stream().map(service -> new ServiceCard(
                service.getId(), service.getName(), service.getDescription(), service.getImageUrl(),
                service.getBranch().getId(), service.getBranch().getName(), service.getServiceCategory().getId(),
                service.getServiceCategory().getName(), Boolean.TRUE.equals(service.getIsCombo()),
                priceOverrides.getOrDefault(service.getId(), service.getBasePrice()),
                durations.getOrDefault(service.getId(), 0L), popularity.getOrDefault(service.getId(), 0L)))
                .filter(item -> item.duration() > 0)
                .sorted(serviceOrder(sort).thenComparing(ServiceCard::id)).toList();
    }

    @Override
    public Page<BarberCard> findBarbers(Long branchId, Long categoryId, Long levelId, String query, String sort, int page) {
        var matches = activeBarbers().stream()
                .filter(barber -> branchId == null || branchId.equals(barber.getBranch().getId()))
                .filter(barber -> levelId == null || barber.getBarberLevel() != null
                        && ACTIVE.equals(barber.getBarberLevel().getStatus()) && levelId.equals(barber.getBarberLevel().getId()))
                .toList();
        Set<Long> categoryServices = categoryId == null ? Set.of() : activeServices().stream()
                .filter(service -> categoryId.equals(service.getServiceCategory().getId()))
                .map(com.BarbershopAppointmentBooking.mvc.entity.Service::getId).collect(Collectors.toSet());
        var rows = barberCards(matches).stream()
                .filter(barber -> categoryId == null || barber.serviceIds().stream().anyMatch(categoryServices::contains))
                .filter(barber -> contains(query, barber.name(), barber.levelName(), barber.bio())
                        || barber.specialties().stream().anyMatch(skill -> contains(query, skill.name())))
                .sorted(barberOrder(sort).thenComparing(BarberCard::id)).toList();
        return paginate(rows, page, 8);
    }

    @Override
    public List<Option> branches() {
        return branches.findByStatusOrderByIdAsc(ACTIVE).stream()
                .map(branch -> new Option(branch.getId(), branch.getName())).toList();
    }

    @Override
    public List<Option> categories() {
        return categories.findByStatusOrderByNameAsc(ACTIVE).stream()
                .map(category -> new Option(category.getId(), category.getName())).toList();
    }

    @Override
    public List<Option> levels() {
        return levels.findByStatusOrderByRankOrderAscIdAsc(ACTIVE).stream()
                .map(level -> new Option(level.getId(), level.getName())).toList();
    }

    private List<com.BarbershopAppointmentBooking.mvc.entity.Service> activeServices() {
        return services.findByStatusAndBranchStatusAndServiceCategoryStatusOrderByIdAsc(ACTIVE, ACTIVE, ACTIVE);
    }

    private List<Barber> activeBarbers() {
        return barbers.findByStatusAndBranchStatusAndAccountStatusOrderByIdAsc(ACTIVE, ACTIVE, ACTIVE);
    }

    private Map<Long, BigDecimal> levelPrices(Long levelId) {
        if (levelId == null || levels.findById(levelId).filter(level -> ACTIVE.equals(level.getStatus())).isEmpty()) {
            return Map.of();
        }
        return prices.findByBarberLevelIdAndStatus(levelId, ACTIVE).stream()
                .collect(Collectors.toMap(price -> price.getService().getId(), ServiceLevelPrice::getPrice));
    }

    private List<BarberCard> barberCards(List<Barber> matches) {
        if (matches.isEmpty()) {
            return List.of();
        }
        var ids = matches.stream().map(Barber::getId).toList();
        var bySpecialty = specialties.findByIdBarberIdIn(ids).stream()
                .filter(link -> ACTIVE.equals(link.getSpecialty().getStatus()))
                .collect(Collectors.groupingBy(link -> link.getId().getBarberId()));
        var bySkill = skills.findByIdBarberIdIn(ids).stream()
                .filter(link -> ACTIVE.equals(link.getService().getStatus())
                        && ACTIVE.equals(link.getService().getServiceCategory().getStatus()))
                .collect(Collectors.groupingBy(link -> link.getId().getBarberId()));
        OffsetDateTime now = OffsetDateTime.now(clock);
        var popularity = counts(trends.barbers(now.minusDays(30), now));
        var reviewStats = reviews.getStatsForBarbers(ids);
        var ratings = catalogReviews.findPublishedRatingTotals(ids).stream()
                .collect(Collectors.toMap(CatalogReviewRepository.RatingTotal::getBarberId,
                        row -> new Rating(row.getRatingSum(), row.getReviewCount())));
        return matches.stream().map(barber -> {
            var level = barber.getBarberLevel();
            var tools = bySpecialty.getOrDefault(barber.getId(), List.<BarberSpecialty>of()).stream()
                    .map(link -> new Option(link.getSpecialty().getId(), link.getSpecialty().getName()))
                    .sorted(Comparator.comparing(Option::name)).toList();
            var serviceIds = bySkill.getOrDefault(barber.getId(), List.<BarberService>of()).stream()
                    .filter(link -> barber.getBranch().getId().equals(link.getService().getBranch().getId()))
                    .map(link -> link.getId().getServiceId()).sorted().toList();
            Integer experience = barber.getCareerStartedOn() == null ? null
                    : Math.max(0, Period.between(barber.getCareerStartedOn(), LocalDate.now(clock)).getYears());
            return new BarberCard(barber.getId(), barber.getAccount().getFullName(), barber.getAvatarUrl(),
                    barber.getBio(), barber.getBranch().getId(), barber.getBranch().getName(),
                    level == null ? null : level.getId(), level == null ? null : level.getName(), tools,
                    serviceIds, experience, reviewStats.get(barber.getId()),
                    ratings.getOrDefault(barber.getId(), new Rating(BigDecimal.ZERO, 0L)),
                    popularity.getOrDefault(barber.getId(), 0L));
        }).toList();
    }

    private static Comparator<ServiceCard> serviceOrder(String sort) {
        return switch (sort == null ? "" : sort) {
            case "price-asc" -> Comparator.comparing(ServiceCard::price);
            case "price-desc" -> Comparator.comparing(ServiceCard::price).reversed();
            case "duration" -> Comparator.comparingLong(ServiceCard::duration);
            default -> Comparator.comparingLong(ServiceCard::bookingCount).reversed();
        };
    }

    private static Comparator<BarberCard> barberOrder(String sort) {
        return switch (sort == null ? "" : sort) {
            case "rating" -> Comparator.comparing(card -> card.rating().sortAverage(),
                    Comparator.nullsLast(Comparator.reverseOrder()));
            case "reviews" -> Comparator.comparingLong((BarberCard card) -> card.rating().count()).reversed();
            case "experience" -> Comparator.comparing(BarberCard::experienceYears,
                    Comparator.nullsLast(Comparator.reverseOrder()));
            default -> Comparator.comparingLong(BarberCard::bookingCount).reversed();
        };
    }

    private static boolean contains(String query, String... values) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String keyword = query.strip().toLowerCase(Locale.ROOT);
        return Arrays.stream(values).filter(Objects::nonNull)
                .anyMatch(value -> value.toLowerCase(Locale.ROOT).contains(keyword));
    }

    private static Map<Long, Long> counts(List<CatalogTrendRepository.Count> counts) {
        return counts.stream().collect(Collectors.toMap(CatalogTrendRepository.Count::getItemId,
                CatalogTrendRepository.Count::getTotal));
    }

    private static <T> Page<T> paginate(List<T> rows, int page, int size) {
        int pages = (rows.size() + size - 1) / size;
        int current = Math.max(1, Math.min(page, pages));
        int from = (current - 1) * size;
        int to = Math.min(rows.size(), from + size);
        return new Page<>(rows.subList(from, to), current, pages, rows.size(), rows.isEmpty() ? 0 : from + 1, to);
    }
}
