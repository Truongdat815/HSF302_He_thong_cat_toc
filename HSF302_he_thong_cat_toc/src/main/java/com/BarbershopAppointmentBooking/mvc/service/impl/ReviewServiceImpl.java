package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.BarberPortfolioDto;
import com.BarbershopAppointmentBooking.mvc.dto.ReviewDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.ReviewForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.ReviewModerationViews;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import com.BarbershopAppointmentBooking.mvc.entity.BarberPortfolio;
import com.BarbershopAppointmentBooking.mvc.entity.Review;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentDetailRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberPortfolioRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ReviewRepository;
import com.BarbershopAppointmentBooking.mvc.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewServiceImpl implements ReviewService {
    private static final String COMPLETED = "COMPLETED";
    private static final String PUBLISHED = "PUBLISHED";
    private static final String HIDDEN = "HIDDEN";
    private static final String DRAFT = "DRAFT";
    private static final String ARCHIVED = "ARCHIVED";
    private static final BigDecimal MIN_RATING = new BigDecimal("1.0");
    private static final BigDecimal MAX_RATING = new BigDecimal("5.0");
    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    private static final Set<String> REVIEW_STATUSES = Set.of(PUBLISHED, HIDDEN);
    private static final Set<String> PORTFOLIO_STATUSES = Set.of(DRAFT, PUBLISHED, ARCHIVED);

    private final ReviewRepository reviewRepository;
    private final AppointmentDetailRepository appointmentDetailRepository;
    private final BarberPortfolioRepository barberPortfolioRepository;
    private final BarberRepository barberRepository;
    private final Clock clock;

    @Override
    @Transactional
    public ReviewDto createReview(Long authenticatedCustomerId, ReviewForm form) {
        if (form == null || form.getAppointmentDetailId() == null) {
            throw new Tv5ValidationException("Thiếu mã công đoạn lịch hẹn cần đánh giá.");
        }
        BigDecimal rating = normalizeHalfStepRating(form.getRating());
        String comment = form.getComment() == null || form.getComment().isBlank()
                ? null
                : form.getComment().strip();
        if (comment != null && comment.length() > 2000) {
            throw new Tv5ValidationException("Nội dung đánh giá tối đa 2000 ký tự.");
        }

        AppointmentDetail detail = appointmentDetailRepository.findById(form.getAppointmentDetailId())
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy công đoạn lịch hẹn."));

        if (!COMPLETED.equals(detail.getStatus())) {
            throw new Tv5ValidationException("Chỉ có thể đánh giá công đoạn đã hoàn thành.");
        }

        Long ownerCustomerId = detail.getAppointmentSchedule()
                .getAppointmentService()
                .getAppointment()
                .getCustomer()
                .getId();
        if (authenticatedCustomerId != null && !authenticatedCustomerId.equals(ownerCustomerId)) {
            throw new Tv5ValidationException("Bạn không có quyền đánh giá lịch hẹn này.");
        }

        if (reviewRepository.existsByAppointmentDetailId(detail.getId())) {
            throw new Tv5ValidationException("Bạn đã đánh giá công đoạn này rồi.");
        }

        var appointmentService = detail.getAppointmentSchedule().getAppointmentService();
        if (appointmentService != null
                && appointmentService.getService() != null
                && Boolean.TRUE.equals(appointmentService.getService().getIsCombo())
                && reviewRepository.existsByAppointmentDetailAppointmentScheduleAppointmentServiceId(appointmentService.getId())) {
            throw new Tv5ValidationException("Bạn đã đánh giá gói Combo này rồi.");
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        Review review = new Review();
        review.setAppointmentDetail(detail);
        review.setRating(rating);
        review.setComment(comment);
        review.setStatus(PUBLISHED);
        review.setCreatedAt(now);
        review.setUpdatedAt(now);

        try {
            return ReviewDto.convertToDto(reviewRepository.saveAndFlush(review));
        } catch (DataIntegrityViolationException ex) {
            throw new Tv5ValidationException("Bạn đã đánh giá công đoạn này rồi.", ex);
        }
    }

    @Override
    public Map<Long, ReviewDto> findByAppointmentDetailIds(Collection<Long> detailIds) {
        if (detailIds == null || detailIds.isEmpty()) {
            return Map.of();
        }
        List<Long> cleanIds = detailIds.stream().filter(Objects::nonNull).distinct().toList();
        if (cleanIds.isEmpty()) {
            return Map.of();
        }
        return reviewRepository.findByAppointmentDetailIdIn(cleanIds).stream()
                .map(ReviewDto::convertToDto)
                .collect(Collectors.toMap(ReviewDto::getAppointmentDetailId, Function.identity(), (left, right) -> left));
    }

    @Override
    public ReviewModerationViews.AdminPageData getModerationPage(
            String tab,
            String statusFilter,
            Long barberId,
            Integer ratingFilter,
            String keyword
    ) {
        String activeTab = "portfolios".equalsIgnoreCase(tab) ? "portfolios" : "reviews";
        String normalizedStatus = normalizeUpper(statusFilter);
        String normalizedKeyword = keyword == null ? "" : keyword.strip().toLowerCase(Locale.ROOT);

        List<Review> allReviews = reviewRepository.findAllWithContextOrderByCreatedAtDesc();
        long publishedReviewCount = allReviews.stream().filter(r -> PUBLISHED.equals(r.getStatus())).count();
        long hiddenReviewCount = allReviews.stream().filter(r -> HIDDEN.equals(r.getStatus())).count();

        List<BarberPortfolio> allPortfolios = barberPortfolioRepository.findAllByOrderByCreatedAtDescIdDesc();
        long draftPortfolioCount = allPortfolios.stream().filter(p -> DRAFT.equals(p.getStatus())).count();
        long publishedPortfolioCount = allPortfolios.stream().filter(p -> PUBLISHED.equals(p.getStatus())).count();
        long archivedPortfolioCount = allPortfolios.stream().filter(p -> ARCHIVED.equals(p.getStatus())).count();

        List<ReviewModerationViews.ReviewRow> filteredReviews = allReviews.stream()
                .filter(r -> !"reviews".equals(activeTab) || normalizedStatus.isEmpty() || normalizedStatus.equals(r.getStatus()))
                .filter(r -> barberId == null || barberId.equals(r.getAppointmentDetail().getBarber().getId()))
                .filter(r -> ratingFilter == null || (r.getRating() != null && ratingFilter.equals(r.getRating().intValue())))
                .filter(r -> matchesKeyword(normalizedKeyword,
                        r.getAppointmentDetail().getBarber().getAccount().getFullName(),
                        r.getAppointmentDetail().getAppointmentSchedule().getAppointmentService().getAppointment().getCustomer().getAccount().getFullName(),
                        r.getAppointmentDetail().getAppointmentSchedule().getAppointmentService().getAppointment().getAppointmentCode(),
                        r.getAppointmentDetail().getAppointmentSchedule().getAppointmentService().getServiceNameSnapshot(),
                        r.getComment()))
                .map(ReviewServiceImpl::toReviewRow)
                .toList();

        List<ReviewModerationViews.PortfolioRow> filteredPortfolios = allPortfolios.stream()
                .filter(p -> !"portfolios".equals(activeTab) || normalizedStatus.isEmpty() || normalizedStatus.equals(p.getStatus()))
                .filter(p -> barberId == null || barberId.equals(p.getBarber().getId()))
                .filter(p -> matchesKeyword(normalizedKeyword,
                        p.getBarber().getAccount().getFullName(),
                        p.getBarber().getBranch().getName(),
                        p.getTitle(),
                        p.getCaption()))
                .map(ReviewServiceImpl::toPortfolioRow)
                .toList();

        List<ReviewModerationViews.BarberOption> barbers = barberRepository.findAllByOrderByIdAsc().stream()
                .map(b -> new ReviewModerationViews.BarberOption(b.getId(), b.getAccount().getFullName()))
                .toList();

        return new ReviewModerationViews.AdminPageData(
                activeTab,
                normalizedStatus,
                barberId,
                ratingFilter,
                keyword == null ? "" : keyword.strip(),
                filteredReviews,
                filteredPortfolios,
                barbers,
                publishedReviewCount,
                hiddenReviewCount,
                draftPortfolioCount,
                publishedPortfolioCount,
                archivedPortfolioCount
        );
    }

    @Override
    @Transactional
    public ReviewDto updateReviewStatus(Long reviewId, String status) {
        String normalized = normalizeUpper(status);
        if (!REVIEW_STATUSES.contains(normalized)) {
            throw new Tv5ValidationException("Trạng thái đánh giá chỉ chấp nhận PUBLISHED hoặc HIDDEN.");
        }
        if (reviewId == null) {
            throw new Tv5ValidationException("Không tìm thấy đánh giá.");
        }
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy đánh giá."));
        review.setStatus(normalized);
        review.setUpdatedAt(OffsetDateTime.now(clock));
        return ReviewDto.convertToDto(reviewRepository.saveAndFlush(review));
    }

    @Override
    @Transactional
    public BarberPortfolioDto updatePortfolioStatus(Long portfolioId, String status) {
        String normalized = normalizeUpper(status);
        if (!PORTFOLIO_STATUSES.contains(normalized)) {
            throw new Tv5ValidationException("Trạng thái portfolio chỉ chấp nhận DRAFT, PUBLISHED hoặc ARCHIVED.");
        }
        if (portfolioId == null) {
            throw new Tv5ValidationException("Không tìm thấy tác phẩm portfolio.");
        }
        BarberPortfolio portfolio = barberPortfolioRepository.findById(portfolioId)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy tác phẩm portfolio."));
        portfolio.setStatus(normalized);
        portfolio.setUpdatedAt(OffsetDateTime.now(clock));
        return BarberPortfolioDto.convertToDto(barberPortfolioRepository.saveAndFlush(portfolio));
    }

    private static ReviewModerationViews.ReviewRow toReviewRow(Review r) {
        var detail = r.getAppointmentDetail();
        var barber = detail.getBarber();
        var schedule = detail.getAppointmentSchedule();
        var appService = schedule.getAppointmentService();
        var appointment = appService.getAppointment();
        return new ReviewModerationViews.ReviewRow(
                r.getId(),
                barber.getId(),
                barber.getAccount().getFullName(),
                appointment.getCustomer().getAccount().getFullName(),
                appointment.getAppointmentCode(),
                appService.getServiceNameSnapshot(),
                schedule.getServiceStage().getName(),
                r.getRating(),
                r.getComment(),
                r.getStatus(),
                r.getCreatedAt(),
                r.getUpdatedAt()
        );
    }

    private static ReviewModerationViews.PortfolioRow toPortfolioRow(BarberPortfolio p) {
        return new ReviewModerationViews.PortfolioRow(
                p.getId(),
                p.getBarber().getId(),
                p.getBarber().getAccount().getFullName(),
                p.getBarber().getBranch().getName(),
                p.getTitle(),
                p.getImageUrl(),
                p.getCaption(),
                p.getSortOrder(),
                p.getStatus(),
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }

    private static BigDecimal normalizeHalfStepRating(BigDecimal raw) {
        if (raw == null || raw.compareTo(MIN_RATING) < 0 || raw.compareTo(MAX_RATING) > 0) {
            throw new Tv5ValidationException("Số sao đánh giá phải từ 1.0 đến 5.0.");
        }
        if (raw.multiply(TWO).stripTrailingZeros().scale() > 0) {
            throw new Tv5ValidationException("Số sao đánh giá chỉ hỗ trợ bước 0.5 từ 1.0 đến 5.0.");
        }
        return raw.setScale(1, RoundingMode.UNNECESSARY);
    }

    private static String normalizeUpper(String raw) {
        return raw == null ? "" : raw.strip().toUpperCase(Locale.ROOT);
    }

    private static boolean matchesKeyword(String keyword, String... fields) {
        if (keyword.isEmpty()) {
            return true;
        }
        for (String field : fields) {
            if (field != null && field.toLowerCase(Locale.ROOT).contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}
