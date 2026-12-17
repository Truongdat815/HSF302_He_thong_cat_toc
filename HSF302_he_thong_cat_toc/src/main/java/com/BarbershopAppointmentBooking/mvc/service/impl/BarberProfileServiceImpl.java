package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.ScheduleAvailabilityDto;
import com.BarbershopAppointmentBooking.mvc.dto.ServiceStageDto;
import com.BarbershopAppointmentBooking.mvc.dto.response.BarberProfileViews;
import com.BarbershopAppointmentBooking.mvc.dto.response.CatalogViews;
import com.BarbershopAppointmentBooking.mvc.entity.BadgeRule;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BarberPortfolio;
import com.BarbershopAppointmentBooking.mvc.entity.BarberService;
import com.BarbershopAppointmentBooking.mvc.entity.Certification;
import com.BarbershopAppointmentBooking.mvc.entity.Review;
import com.BarbershopAppointmentBooking.mvc.entity.ScheduleTemplate;
import com.BarbershopAppointmentBooking.mvc.exception.ScheduleException;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.BadgeRuleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberPortfolioRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.CertificationRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ReviewRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ScheduleTemplateRepository;
import com.BarbershopAppointmentBooking.mvc.service.BarberProfileService;
import com.BarbershopAppointmentBooking.mvc.service.CatalogService;
import com.BarbershopAppointmentBooking.mvc.service.PricingService;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BarberProfileServiceImpl implements BarberProfileService {
    private static final String ACTIVE = "ACTIVE";
    private static final String VERIFIED = "VERIFIED";
    private static final String PUBLISHED = "PUBLISHED";
    private static final int DEFAULT_SLOT_DURATION_MINUTES = 30;
    private static final int UPCOMING_DAYS = 7;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_PILL_FMT = DateTimeFormatter.ofPattern("dd/MM");

    private final BarberRepository barberRepository;
    private final BarberServiceRepository barberServiceRepository;
    private final CertificationRepository certificationRepository;
    private final BarberPortfolioRepository barberPortfolioRepository;
    private final ScheduleTemplateRepository scheduleTemplateRepository;
    private final ReviewRepository reviewRepository;
    private final BadgeRuleRepository badgeRuleRepository;
    private final CatalogService catalogService;
    private final PricingService pricingService;
    private final ScheduleService scheduleService;
    private final Clock clock;

    @Override
    public BarberProfileViews.ProfilePage getPublicProfile(Long barberId) {
        Barber barber = requireActiveBarber(barberId);
        CatalogViews.BarberCard card = catalogService.getBarberProfile(barberId);
        if (card == null) {
            throw new Tv5ValidationException("Không tìm thấy hồ sơ thợ đang hoạt động.");
        }

        ZoneId zone = ZoneId.of(barber.getBranch().getTimezone());
        LocalDate branchToday = LocalDate.now(clock.withZone(zone));

        List<BarberProfileViews.OfferedService> offeredServices = loadOfferedServices(barber);
        List<BarberProfileViews.CertificationItem> certifications = loadVerifiedCertifications(barberId, branchToday);
        List<BarberProfileViews.PortfolioItem> portfolio = loadPublishedPortfolio(barberId);
        List<BarberProfileViews.WeeklyDaySchedule> weeklySchedule = loadWeeklySchedule(barberId, branchToday);
        List<BarberProfileViews.RatingBucket> ratingDistribution = loadRatingDistribution(barberId);
        List<BarberProfileViews.ReviewItem> reviews = reviewRepository.findPublishedWithDetailsByBarberId(barberId).stream()
                .map(BarberProfileServiceImpl::toReviewItem)
                .toList();

        String badgeIconUrl = resolveBadgeIconUrl(card.stats() != null ? card.stats().badgeName() : null);
        List<BarberProfileViews.DateOption> upcomingDates = buildUpcomingDates(branchToday);

        return new BarberProfileViews.ProfilePage(
                card,
                barber.getBranch().getAddress(),
                barber.getBranch().getPhone(),
                barber.getBranch().getTimezone(),
                sanitizeExternalHttpsUrl(barber.getInstagramUrl()),
                badgeIconUrl,
                offeredServices,
                certifications,
                portfolio,
                weeklySchedule,
                ratingDistribution,
                reviews,
                upcomingDates,
                branchToday
        );
    }

    @Override
    @Transactional
    public BarberProfileViews.SlotLookupResponse lookupAvailableSlots(Long barberId, LocalDate date, Long serviceId) {
        Barber barber = requireActiveBarber(barberId);
        Long branchId = barber.getBranch().getId();
        ZoneId zone = ZoneId.of(barber.getBranch().getTimezone());
        LocalDate targetDate = date != null ? date : LocalDate.now(clock.withZone(zone));

        int durationMinutes = DEFAULT_SLOT_DURATION_MINUTES;
        if (serviceId != null) {
            int stageSum = catalogService.getActiveStages(serviceId).stream()
                    .mapToInt(ServiceStageDto::getEstimatedDurationMinutes)
                    .sum();
            if (stageSum > 0) {
                durationMinutes = stageSum;
            }
        }

        try {
            ScheduleAvailabilityDto availability = scheduleService.getAvailableSlots(
                    branchId, barberId, targetDate, durationMinutes);
            List<BarberProfileViews.SlotOption> slots = availability.slots().stream()
                    .map(slot -> new BarberProfileViews.SlotOption(
                            slot.start().atZoneSameInstant(zone).toLocalTime().format(TIME_FMT),
                            slot.end().atZoneSameInstant(zone).toLocalTime().format(TIME_FMT),
                            slot.start(),
                            slot.end()
                    ))
                    .toList();
            return new BarberProfileViews.SlotLookupResponse(
                    barberId,
                    branchId,
                    targetDate,
                    durationMinutes,
                    availability.timezone(),
                    availability.reason(),
                    describeAvailabilityReason(availability.reason(), slots.size()),
                    slots
            );
        } catch (ScheduleException ex) {
            return new BarberProfileViews.SlotLookupResponse(
                    barberId,
                    branchId,
                    targetDate,
                    durationMinutes,
                    zone.getId(),
                    "UNAVAILABLE",
                    ex.getMessage(),
                    List.of()
            );
        }
    }

    private Barber requireActiveBarber(Long barberId) {
        if (barberId == null) {
            throw new Tv5ValidationException("Không tìm thấy hồ sơ thợ đang hoạt động.");
        }
        Barber barber = barberRepository.findById(barberId)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy hồ sơ thợ đang hoạt động."));
        if (!ACTIVE.equals(barber.getStatus())
                || barber.getAccount() == null || !ACTIVE.equals(barber.getAccount().getStatus())
                || barber.getBranch() == null || !ACTIVE.equals(barber.getBranch().getStatus())) {
            throw new Tv5ValidationException("Không tìm thấy hồ sơ thợ đang hoạt động.");
        }
        return barber;
    }

    private List<BarberProfileViews.OfferedService> loadOfferedServices(Barber barber) {
        Long branchId = barber.getBranch().getId();
        return barberServiceRepository.findByIdBarberIdIn(List.of(barber.getId())).stream()
                .map(BarberService::getService)
                .filter(svc -> ACTIVE.equals(svc.getStatus())
                        && svc.getServiceCategory() != null
                        && ACTIVE.equals(svc.getServiceCategory().getStatus())
                        && svc.getBranch() != null
                        && branchId.equals(svc.getBranch().getId()))
                .sorted(Comparator.comparing(com.BarbershopAppointmentBooking.mvc.entity.Service::getId))
                .map(svc -> {
                    long duration = catalogService.getActiveStages(svc.getId()).stream()
                            .mapToLong(ServiceStageDto::getEstimatedDurationMinutes)
                            .sum();
                    return new BarberProfileViews.OfferedService(
                            svc.getId(),
                            svc.getName(),
                            svc.getDescription(),
                            svc.getServiceCategory().getName(),
                            Boolean.TRUE.equals(svc.getIsCombo()),
                            pricingService.resolvePrice(svc.getId(), barber.getId()),
                            duration,
                            sanitizeDisplayUrl(svc.getImageUrl())
                    );
                })
                .toList();
    }

    private List<BarberProfileViews.CertificationItem> loadVerifiedCertifications(Long barberId, LocalDate branchToday) {
        return certificationRepository.findByBarberIdOrderByCreatedAtDescIdDesc(barberId).stream()
                .filter(cert -> VERIFIED.equals(cert.getVerificationStatus()))
                .filter(cert -> cert.getExpiresOn() == null || !cert.getExpiresOn().isBefore(branchToday))
                .map(cert -> new BarberProfileViews.CertificationItem(
                        cert.getId(),
                        cert.getName(),
                        cert.getIssuer(),
                        cert.getIssuedOn(),
                        cert.getExpiresOn(),
                        sanitizeExternalHttpsUrl(cert.getCertificateUrl())
                ))
                .toList();
    }

    private List<BarberProfileViews.PortfolioItem> loadPublishedPortfolio(Long barberId) {
        return barberPortfolioRepository.findByBarberIdAndStatusOrderBySortOrderAscIdAsc(barberId, PUBLISHED).stream()
                .map(item -> new BarberProfileViews.PortfolioItem(
                        item.getId(),
                        item.getTitle(),
                        sanitizeDisplayUrl(item.getImageUrl()),
                        item.getCaption(),
                        item.getSortOrder()
                ))
                .filter(item -> item.imageUrl() != null)
                .toList();
    }

    private List<BarberProfileViews.WeeklyDaySchedule> loadWeeklySchedule(Long barberId, LocalDate branchToday) {
        List<ScheduleTemplate> activeTemplates = scheduleTemplateRepository
                .findByBarberIdAndStatusOrderByDayOfWeekAscStartsLocalAsc(barberId, ACTIVE).stream()
                .filter(t -> !t.getEffectiveFrom().isAfter(branchToday)
                        && (t.getEffectiveTo() == null || !t.getEffectiveTo().isBefore(branchToday)))
                .toList();

        Map<Integer, List<ScheduleTemplate>> byDay = activeTemplates.stream()
                .filter(t -> t.getDayOfWeek() != null)
                .collect(Collectors.groupingBy(t -> t.getDayOfWeek().intValue()));

        List<BarberProfileViews.WeeklyDaySchedule> days = new ArrayList<>(7);
        for (int day = 1; day <= 7; day++) {
            List<ScheduleTemplate> dayTemplates = byDay.getOrDefault(day, List.of());
            List<ScheduleTemplate> workingShifts = dayTemplates.stream()
                    .filter(t -> "WORKING".equals(t.getType()))
                    .toList();
            List<ScheduleTemplate> breakShifts = dayTemplates.stream()
                    .filter(t -> "BREAK".equals(t.getType()))
                    .toList();

            if (workingShifts.isEmpty()) {
                days.add(new BarberProfileViews.WeeklyDaySchedule(day, dayLabel(day), false, "Nghỉ định kỳ"));
            } else {
                String workingText = workingShifts.stream()
                        .map(t -> t.getStartsLocal().format(TIME_FMT) + " - " + t.getEndsLocal().format(TIME_FMT))
                        .collect(Collectors.joining(", "));
                if (!breakShifts.isEmpty()) {
                    String breakText = breakShifts.stream()
                            .map(t -> t.getStartsLocal().format(TIME_FMT) + " - " + t.getEndsLocal().format(TIME_FMT))
                            .collect(Collectors.joining(", "));
                    workingText = workingText + " (nghỉ " + breakText + ")";
                }
                days.add(new BarberProfileViews.WeeklyDaySchedule(day, dayLabel(day), true, workingText));
            }
        }
        return List.copyOf(days);
    }

    private List<BarberProfileViews.RatingBucket> loadRatingDistribution(Long barberId) {
        Map<Integer, Long> counts = new HashMap<>();
        long total = 0L;
        for (ReviewRepository.RatingBucketCount bucket : reviewRepository.countPublishedRatingsByBarber(barberId)) {
            if (bucket.getRating() != null) {
                int star = bucket.getRating().intValue();
                long bucketTotal = bucket.getTotal();
                counts.merge(star, bucketTotal, Long::sum);
                total += bucketTotal;
            }
        }

        List<BarberProfileViews.RatingBucket> result = new ArrayList<>(5);
        for (int star = 5; star >= 1; star--) {
            long count = counts.getOrDefault(star, 0L);
            int percent = total == 0 ? 0 : (int) Math.round((count * 100.0) / total);
            result.add(new BarberProfileViews.RatingBucket(star, count, percent));
        }
        return List.copyOf(result);
    }

    private String resolveBadgeIconUrl(String badgeName) {
        if (badgeName == null || badgeName.isBlank()) {
            return null;
        }
        return badgeRuleRepository.findByStatusOrderByRankOrderAscIdAsc(ACTIVE).stream()
                .filter(rule -> badgeName.equals(rule.getName()))
                .map(BadgeRule::getIconUrl)
                .map(BarberProfileServiceImpl::sanitizeDisplayUrl)
                .filter(url -> url != null)
                .findFirst()
                .orElse(null);
    }

    private static List<BarberProfileViews.DateOption> buildUpcomingDates(LocalDate branchToday) {
        List<BarberProfileViews.DateOption> dates = new ArrayList<>(UPCOMING_DAYS);
        for (int offset = 0; offset < UPCOMING_DAYS; offset++) {
            LocalDate date = branchToday.plusDays(offset);
            String label = switch (offset) {
                case 0 -> "Hôm nay";
                case 1 -> "Ngày mai";
                default -> shortDayLabel(date.getDayOfWeek());
            };
            dates.add(new BarberProfileViews.DateOption(date, date.format(DATE_PILL_FMT), label, offset == 0));
        }
        return List.copyOf(dates);
    }

    private static BarberProfileViews.ReviewItem toReviewItem(Review review) {
        var detail = review.getAppointmentDetail();
        var schedule = detail.getAppointmentSchedule();
        var appService = schedule.getAppointmentService();
        String customerName = appService.getAppointment().getCustomer().getAccount().getFullName();
        return new BarberProfileViews.ReviewItem(
                review.getId(),
                customerName,
                appService.getServiceNameSnapshot(),
                schedule.getServiceStage().getName(),
                review.getRating(),
                review.getComment(),
                review.getCreatedAt()
        );
    }

    private static String describeAvailabilityReason(String reason, int slotCount) {
        return switch (reason == null ? "" : reason) {
            case "AVAILABLE" -> "Có " + slotCount + " khung giờ trống.";
            case "DAY_OFF" -> "Thợ nghỉ làm vào ngày đã chọn.";
            case "NO_SLOTS" -> "Đã hết khung giờ trống phù hợp trong ngày này.";
            case "INACTIVE" -> "Thợ tạm ngừng nhận lịch.";
            default -> "Không có khung giờ khả dụng.";
        };
    }

    private static String dayLabel(int dayOfWeek) {
        return switch (dayOfWeek) {
            case 1 -> "Thứ 2";
            case 2 -> "Thứ 3";
            case 3 -> "Thứ 4";
            case 4 -> "Thứ 5";
            case 5 -> "Thứ 6";
            case 6 -> "Thứ 7";
            case 7 -> "Chủ nhật";
            default -> "Ngày " + dayOfWeek;
        };
    }

    private static String shortDayLabel(DayOfWeek dayOfWeek) {
        return switch (dayOfWeek) {
            case MONDAY -> "Thứ 2";
            case TUESDAY -> "Thứ 3";
            case WEDNESDAY -> "Thứ 4";
            case THURSDAY -> "Thứ 5";
            case FRIDAY -> "Thứ 6";
            case SATURDAY -> "Thứ 7";
            case SUNDAY -> "CN";
        };
    }

    private static String sanitizeExternalHttpsUrl(String raw) {
        return sanitizeUrl(raw, false, false);
    }

    private static String sanitizeDisplayUrl(String raw) {
        return sanitizeUrl(raw, true, true);
    }

    private static String sanitizeUrl(String raw, boolean allowHttp, boolean allowRelative) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.strip();
        if (trimmed.chars().anyMatch(Character::isWhitespace) || trimmed.contains("\\") || trimmed.contains("..")) {
            return null;
        }
        if (allowRelative && trimmed.startsWith("/") && !trimmed.startsWith("//")) {
            return trimmed;
        }
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme();
            boolean allowedScheme = "https".equalsIgnoreCase(scheme) || (allowHttp && "http".equalsIgnoreCase(scheme));
            if (allowedScheme && uri.getHost() != null && !uri.getHost().isBlank()) {
                return trimmed;
            }
        } catch (IllegalArgumentException ignored) {
        }
        return null;
    }
}
