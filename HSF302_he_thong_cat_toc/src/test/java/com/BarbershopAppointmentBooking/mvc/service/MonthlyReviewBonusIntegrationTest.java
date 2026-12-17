package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.booking.AppointmentViewDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.BookingRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPortalRequests;
import com.BarbershopAppointmentBooking.mvc.dto.request.PaymentCollectionForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ScheduleRequests;
import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Appointment;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentService;
import com.BarbershopAppointmentBooking.mvc.entity.BadgeRule;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BarberCommission;
import com.BarbershopAppointmentBooking.mvc.entity.BarberLevel;
import com.BarbershopAppointmentBooking.mvc.entity.BarberPayRate;
import com.BarbershopAppointmentBooking.mvc.entity.BarberPayroll;
import com.BarbershopAppointmentBooking.mvc.entity.BarberService;
import com.BarbershopAppointmentBooking.mvc.entity.BarberServiceId;
import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import com.BarbershopAppointmentBooking.mvc.entity.PayrollPeriod;
import com.BarbershopAppointmentBooking.mvc.entity.Review;
import com.BarbershopAppointmentBooking.mvc.entity.ScheduleTemplate;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceCategory;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.BarberCommissionRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberPayrollRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BranchRepository;
import com.BarbershopAppointmentBooking.mvc.repository.PayrollPeriodRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:review-bonus-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop",
        "payroll.review-enabled=true"
})
@ActiveProfiles("test")
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
@Transactional
@Import(MonthlyReviewBonusIntegrationTest.TimeConfig.class)
class MonthlyReviewBonusIntegrationTest {
    private static final Instant INITIAL_INSTANT = Instant.parse("2026-12-09T01:00:00Z");
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @TestConfiguration
    static class TimeConfig {
        @Bean
        @Primary
        MutableClock reviewBonusTestClock() {
            return new MutableClock(INITIAL_INSTANT);
        }
    }

    static class MutableClock extends Clock {
        private Instant instant;

        MutableClock(Instant instant) {
            this.instant = instant;
        }

        void setInstant(Instant instant) {
            this.instant = instant;
        }

        @Override
        public ZoneId getZone() {
            return ZONE;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant, zone);
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }

    @Autowired EntityManager em;
    @Autowired MockMvc mvc;
    @Autowired MutableClock clock;
    @Autowired MonthlyReviewBonusService monthlyReviewBonusService;
    @Autowired BookingService bookingService;
    @Autowired ScheduleService scheduleService;
    @Autowired PaymentService paymentService;
    @Autowired BarberPortalService barberPortalService;
    @Autowired PayrollService payrollService;
    @Autowired PayrollPeriodService payrollPeriodService;
    @Autowired BranchRepository branchRepository;
    @Autowired PayrollPeriodRepository payrollPeriodRepository;
    @Autowired BarberCommissionRepository barberCommissionRepository;
    @Autowired BarberPayrollRepository barberPayrollRepository;

    @BeforeEach
    void resetClock() {
        clock.setInstant(INITIAL_INSTANT);
    }

    @Test
    void previewHandlesEmptyDatabaseGracefullyWithoutWritingPeriods() {
        assertThat(branchRepository.count()).isZero();

        var emptyPage = monthlyReviewBonusService.preview(null, null);
        assertThat(emptyPage.branches()).isEmpty();
        assertThat(emptyPage.branchId()).isNull();
        assertThat(emptyPage.branchName()).isNull();
        assertThat(emptyPage.windowFrom()).isNull();
        assertThat(emptyPage.windowTo()).isNull();
        assertThat(emptyPage.periodStatus()).isNull();
        assertThat(emptyPage.tiers()).isEmpty();
        assertThat(emptyPage.barbers()).isEmpty();
        assertThat(emptyPage.maxAllowedReviewPercent()).isEqualByComparingTo("0.00");
        assertThat(emptyPage.maxBaseAndShiftPercent()).isEqualByComparingTo("0.00");
        assertThat(emptyPage.maxBadgePercent()).isEqualByComparingTo("0.00");
        assertThat(emptyPage.maxLevelPercent()).isEqualByComparingTo("0.00");
        assertThat(payrollPeriodRepository.count()).isZero();

        assertThat(monthlyReviewBonusService.maximum(null)).isEqualByComparingTo("0.00");
        assertThatThrownBy(() -> monthlyReviewBonusService.maximum(999L))
                .isInstanceOf(Tv5ValidationException.class);
        assertThatThrownBy(() -> monthlyReviewBonusService.preview(999L, null))
                .isInstanceOf(Tv5ValidationException.class);
    }

    @Test
    void countsQualifiedOrdersByAppointmentAverageBranchVisibilityAndHalfOpenWindow() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        Branch branch1 = branch("4M1W Q1", now);
        Branch branch2 = branch("4M1W Q3", now);
        BarberLevel level = level("Master", 1, BigDecimal.ZERO, "ACTIVE", now);
        Barber barber = barber("Thợ Minh", branch1, level, now);
        Customer customer = customer("Khách An", now);
        ServiceCategory cat = category("Cắt gội", now);

        var singleSvc = service(branch1, cat, "Cắt đơn", new BigDecimal("120000"), false, now);
        ServiceStage singleStage = stage(singleSvc, "Cắt", 1, 30, 0, now);

        var comboSvc = service(branch1, cat, "Combo 2 bước", new BigDecimal("250000"), true, now);
        ServiceStage comboStage1 = stage(comboSvc, "Gội", 1, 20, 0, now);
        ServiceStage comboStage2 = stage(comboSvc, "Cắt tạo kiểu", 2, 40, 0, now);

        var branch2Svc = service(branch2, cat, "Cắt Q3", new BigDecimal("130000"), false, now);
        ServiceStage branch2Stage = stage(branch2Svc, "Cắt Q3", 1, 30, 0, now);
        em.flush();

        monthlyReviewBonusService.changeTier(branch1.getId(), null, 1, new BigDecimal("3.00"), false);
        monthlyReviewBonusService.changeTier(branch1.getId(), null, 2, new BigDecimal("6.00"), false);

        OffsetDateTime from = LocalDate.of(2026, 11, 26).atStartOfDay(ZONE).toOffsetDateTime();
        OffsetDateTime to = LocalDate.of(2026, 12, 26).atStartOfDay(ZONE).toOffsetDateTime();

        // 1. Exact 4.5 rating at inclusive start boundary -> COUNTS (1)
        AppointmentDetail d1 = completedDetail(branch1, customer, singleSvc, singleStage, barber, "COMPLETED", now);
        review(d1, new BigDecimal("4.5"), "PUBLISHED", from);

        // 2. Rating 4.0 -> EXCLUDED
        AppointmentDetail d2 = completedDetail(branch1, customer, singleSvc, singleStage, barber, "COMPLETED", now);
        review(d2, new BigDecimal("4.0"), "PUBLISHED", from.plusDays(3));

        // 3. HIDDEN 5.0 -> EXCLUDED
        AppointmentDetail d3 = completedDetail(branch1, customer, singleSvc, singleStage, barber, "COMPLETED", now);
        review(d3, new BigDecimal("5.0"), "HIDDEN", from.plusDays(4));

        // 4. Non-COMPLETED detail 5.0 -> EXCLUDED
        AppointmentDetail d4 = completedDetail(branch1, customer, singleSvc, singleStage, barber, "CONFIRMED", now);
        review(d4, new BigDecimal("5.0"), "PUBLISHED", from.plusDays(5));

        // 5. Combo 2 stages: (5.0 + 4.0) / 2 = 4.50 -> COUNTS ONCE as 1 appointment (2 total qualified)
        List<AppointmentDetail> comboQualifying = comboDetails(branch1, customer, comboSvc, comboStage1, comboStage2, barber, now);
        review(comboQualifying.get(0), new BigDecimal("5.0"), "PUBLISHED", from.plusDays(6));
        review(comboQualifying.get(1), new BigDecimal("4.0"), "PUBLISHED", from.plusDays(6).plusMinutes(30));

        // 6. Combo 2 stages: (4.5 + 4.0) / 2 = 4.25 -> EXCLUDED
        List<AppointmentDetail> comboBelow = comboDetails(branch1, customer, comboSvc, comboStage1, comboStage2, barber, now);
        review(comboBelow.get(0), new BigDecimal("4.5"), "PUBLISHED", from.plusDays(7));
        review(comboBelow.get(1), new BigDecimal("4.0"), "PUBLISHED", from.plusDays(7).plusMinutes(30));

        // 7. Window boundary exclusions: < from and == to
        AppointmentDetail beforeWindow = completedDetail(branch1, customer, singleSvc, singleStage, barber, "COMPLETED", now);
        review(beforeWindow, new BigDecimal("5.0"), "PUBLISHED", from.minusSeconds(1));
        AppointmentDetail atUpperBound = completedDetail(branch1, customer, singleSvc, singleStage, barber, "COMPLETED", now);
        review(atUpperBound, new BigDecimal("5.0"), "PUBLISHED", to);

        // 8. Branch isolation: 5.0 review on branch2 + transfer barber to branch2
        AppointmentDetail otherBranchDetail = completedDetail(branch2, customer, branch2Svc, branch2Stage, barber, "COMPLETED", now);
        review(otherBranchDetail, new BigDecimal("5.0"), "PUBLISHED", from.plusDays(8));
        barber.setBranch(branch2);
        em.flush();

        assertThat(monthlyReviewBonusService.percent(branch1.getId(), barber.getId(), from, to))
                .isEqualByComparingTo("6.00");
        assertThat(monthlyReviewBonusService.percent(branch2.getId(), barber.getId(), from, to))
                .isEqualByComparingTo("0.00");

        monthlyReviewBonusService.changeTier(branch2.getId(), null, 1, new BigDecimal("4.00"), false);
        assertThat(monthlyReviewBonusService.percent(branch2.getId(), barber.getId(), from, to))
                .isEqualByComparingTo("4.00");

        // Null/invalid inputs always return 0.00
        assertThat(monthlyReviewBonusService.percent(null, barber.getId(), from, to)).isEqualByComparingTo("0.00");
        assertThat(monthlyReviewBonusService.percent(branch1.getId(), null, from, to)).isEqualByComparingTo("0.00");
        assertThat(monthlyReviewBonusService.percent(branch1.getId(), barber.getId(), to, from)).isEqualByComparingTo("0.00");
        assertThat(monthlyReviewBonusService.percent(branch1.getId(), barber.getId(), from, from)).isEqualByComparingTo("0.00");
    }

    @Test
    void payrollPeriodCloseAppliesReviewBonusToBarberCommissionAndBarberPayroll() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        LocalDate bookingDate = LocalDate.of(2026, 12, 10);
        Branch branch = branch("4M1W Trung Tâm", now);
        BarberLevel level = level("Senior", 1, BigDecimal.ZERO, "ACTIVE", now);
        Barber barber = barber("Thợ Hùng", branch, level, now);
        Customer customer = customer("Khách Bình", now);
        ServiceCategory cat = category("Tạo kiểu", now);
        var svc = service(branch, cat, "Cắt tạo kiểu", new BigDecimal("200000.00"), false, now);
        ServiceStage stage = stage(svc, "Cắt", 1, 30, 0, now);
        linkSkill(barber, svc);
        seedSchedule(branch, barber, bookingDate, now);
        em.flush();

        // 50% base rate + default 10% shift cap -> 40% headroom
        payrollService.saveRate(branch.getId(), barber.getId(), stage.getId(),
                LocalDate.of(2026, 12, 1), new BarberPayRateForm(new BigDecimal("50.00")));
        monthlyReviewBonusService.changeTier(branch.getId(), null, 1, new BigDecimal("5.00"), false);

        AppointmentViewDto booked = bookingService.createBooking(BookingRequestDto.builder()
                .branchId(branch.getId())
                .customerId(customer.getId())
                .serviceIds(List.of(svc.getId()))
                .barberId(barber.getId())
                .appointmentDate(bookingDate)
                .startTime(LocalTime.of(10, 0))
                .contactName("Khách Bình")
                .contactPhone("0912000111")
                .policyAccepted(true)
                .build());

        Long detailId = booked.getSchedules().getFirst().getAppointmentDetailId();
        AppointmentDetail detail = em.find(AppointmentDetail.class, detailId);
        detail.setStatus("IN_PROGRESS");
        em.flush();
        barberPortalService.completeTask(barber.getId(), detailId, new BarberPortalRequests.Completion(null));

        var collect = new PaymentCollectionForm();
        collect.setAppointmentId(booked.getAppointmentId());
        collect.setMethod("CASH");
        collect.setAmount(new BigDecimal("200000.00"));
        collect.setIdempotencyKey("review-bonus-close-pay");
        paymentService.recordCollection(collect);

        review(detail, new BigDecimal("4.5"), "PUBLISHED", bookingDate.atTime(12, 0).atZone(ZONE).toOffsetDateTime());
        em.flush();

        var openPreview = monthlyReviewBonusService.preview(branch.getId(), YearMonth.of(2026, 12));
        assertThat(openPreview.periodStatus()).isEqualTo("OPEN");
        assertThat(openPreview.barbers()).singleElement().satisfies(bp -> {
            assertThat(bp.barberId()).isEqualTo(barber.getId());
            assertThat(bp.publishedReviewCount()).isEqualTo(1L);
            assertThat(bp.qualifiedOrderCount()).isEqualTo(1L);
            assertThat(bp.matchedMinimum()).isEqualTo(1);
            assertThat(bp.bonusPercent()).isEqualByComparingTo("5.00");
        });

        PayrollPeriod openPeriod = payrollPeriodRepository.findByBranchIdAndStatus(branch.getId(), "OPEN").orElseThrow();
        List<BarberCommission> beforeClose = barberCommissionRepository.findByPayrollPeriodId(openPeriod.getId());
        assertThat(beforeClose).hasSize(1);
        assertThat(beforeClose.getFirst().getCommissionPercent()).isEqualByComparingTo("50.00");
        assertThat(beforeClose.getFirst().getReviewBonusPercent()).isNull();

        // Advance past 2026-12-26 00:00+07:00 and close December period
        clock.setInstant(Instant.parse("2026-12-26T01:00:00Z"));
        payrollPeriodService.catchUp(branch.getId());
        em.flush();
        em.clear();

        PayrollPeriod closedPeriod = payrollPeriodRepository
                .findByBranchIdAndPayrollMonth(branch.getId(), LocalDate.of(2026, 12, 1))
                .orElseThrow();
        assertThat(closedPeriod.getStatus()).isEqualTo("CLOSED");

        List<BarberCommission> afterClose = barberCommissionRepository.findByPayrollPeriodId(closedPeriod.getId());
        assertThat(afterClose).hasSize(1);
        assertThat(afterClose.getFirst().getReviewBonusPercent()).isEqualByComparingTo("5.00");
        assertThat(afterClose.getFirst().getCommissionPercent()).isEqualByComparingTo("55.00");

        List<BarberPayroll> payrolls = barberPayrollRepository.findByPayrollPeriodId(closedPeriod.getId());
        assertThat(payrolls).singleElement().satisfies(bp -> {
            assertThat(bp.getBarberId()).isEqualTo(barber.getId());
            assertThat(bp.getGrossEarned()).isEqualByComparingTo("110000");
            assertThat(bp.getEligibleIncrease()).isEqualByComparingTo("110000");
            assertThat(bp.getClosingBalance()).isEqualByComparingTo("110000");
        });

        var closedPreview = monthlyReviewBonusService.preview(branch.getId(), YearMonth.of(2026, 12));
        assertThat(closedPreview.periodStatus()).isEqualTo("CLOSED");
        assertThat(closedPreview.barbers()).singleElement().satisfies(bp ->
                assertThat(bp.bonusPercent()).isEqualByComparingTo("5.00"));
    }

    @Test
    void changeTierEnforces100PercentCapAgainstStaticConfigAndOpenCommissions() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        Branch branch = branch("4M1W Cap Test", now);
        BarberLevel activeLevel = level("Master", 1, new BigDecimal("5.00"), "ACTIVE", now);
        level("Inactive Level", 2, new BigDecimal("50.00"), "INACTIVE", now);
        badge("Active Badge", 1, new BigDecimal("10.00"), "ACTIVE", now);
        badge("Inactive Badge", 2, new BigDecimal("50.00"), "INACTIVE", now);

        Barber barber = barber("Thợ Long", branch, activeLevel, now);
        Customer customer = customer("Khách Dũng", now);
        ServiceCategory cat = category("Cắt", now);
        var svc = service(branch, cat, "Classic Cut", new BigDecimal("150000"), false, now);
        ServiceStage stage = stage(svc, "Cut", 1, 30, 0, now);

        BarberPayRate rate = new BarberPayRate();
        rate.setBarber(barber);
        rate.setStage(stage);
        rate.setEffectiveFrom(LocalDate.of(2026, 12, 1));
        rate.setCommissionPercent(new BigDecimal("60.00"));
        rate.setUpdatedAt(now);
        em.persist(rate);
        em.flush();

        // Static headroom = 100 - (60 base + 10 default shift) - 10 active badge - 5 active level = 15%
        var preview = monthlyReviewBonusService.preview(branch.getId(), YearMonth.of(2026, 12));
        assertThat(preview.maxBaseAndShiftPercent()).isEqualByComparingTo("70.00");
        assertThat(preview.maxBadgePercent()).isEqualByComparingTo("10.00");
        assertThat(preview.maxLevelPercent()).isEqualByComparingTo("5.00");
        assertThat(preview.maxAllowedReviewPercent()).isEqualByComparingTo("15.00");
        assertThat(payrollPeriodRepository.count()).isZero();

        assertThatThrownBy(() -> monthlyReviewBonusService.changeTier(
                branch.getId(), null, 3, new BigDecimal("15.01"), false))
                .isInstanceOf(Tv5ValidationException.class);
        assertThatThrownBy(() -> monthlyReviewBonusService.changeTier(
                branch.getId(), null, 0, new BigDecimal("5.00"), false))
                .isInstanceOf(Tv5ValidationException.class);
        assertThatThrownBy(() -> monthlyReviewBonusService.changeTier(
                branch.getId(), null, 3, new BigDecimal("5.123"), false))
                .isInstanceOf(Tv5ValidationException.class);
        assertThatThrownBy(() -> monthlyReviewBonusService.changeTier(
                branch.getId(), null, 3, new BigDecimal("-1.00"), false))
                .isInstanceOf(Tv5ValidationException.class);

        monthlyReviewBonusService.changeTier(branch.getId(), null, 10, new BigDecimal("15.00"), false);
        monthlyReviewBonusService.changeTier(branch.getId(), null, 5, new BigDecimal("8.00"), false);
        assertThat(monthlyReviewBonusService.maximum(branch.getId())).isEqualByComparingTo("15.00");
        assertThat(monthlyReviewBonusService.preview(branch.getId(), YearMonth.of(2026, 12)).tiers())
                .containsExactly(
                        new MonthlyReviewBonusService.Tier(5, new BigDecimal("8.00")),
                        new MonthlyReviewBonusService.Tier(10, new BigDecimal("15.00"))
                );

        // Duplicate minimum rejected
        assertThatThrownBy(() -> monthlyReviewBonusService.changeTier(
                branch.getId(), null, 5, new BigDecimal("9.00"), false))
                .isInstanceOf(Tv5ValidationException.class);

        // Edit & remove
        monthlyReviewBonusService.changeTier(branch.getId(), 10, 8, new BigDecimal("12.00"), false);
        monthlyReviewBonusService.changeTier(branch.getId(), 5, null, null, true);
        assertThat(monthlyReviewBonusService.preview(branch.getId(), YearMonth.of(2026, 12)).tiers())
                .containsExactly(new MonthlyReviewBonusService.Tier(8, new BigDecimal("12.00")));

        // Existing OPEN period BarberCommission with 95% total and 3% prior review bonus -> 92% without review -> 8% open headroom
        PayrollPeriod openPeriod = new PayrollPeriod();
        openPeriod.setBranchId(branch.getId());
        openPeriod.setPayrollMonth(LocalDate.of(2026, 12, 1));
        openPeriod.setClosingDay((short) 25);
        openPeriod.setTimezone("Asia/Ho_Chi_Minh");
        openPeriod.setStartsAt(LocalDate.of(2026, 11, 26).atStartOfDay(ZONE).toOffsetDateTime());
        openPeriod.setEndsAt(LocalDate.of(2026, 12, 26).atStartOfDay(ZONE).toOffsetDateTime());
        openPeriod.setStatus("OPEN");
        em.persist(openPeriod);
        em.flush();

        AppointmentDetail detail = completedDetail(branch, customer, svc, stage, barber, "COMPLETED", now);
        BarberCommission openCredit = new BarberCommission();
        openCredit.setLine(detail.getAppointmentSchedule().getAppointmentService());
        openCredit.setDetail(detail);
        openCredit.setBarber(barber);
        openCredit.setCommissionPercent(new BigDecimal("95.00"));
        openCredit.setReviewBonusPercent(new BigDecimal("3.00"));
        openCredit.setEarnedAt(now);
        openCredit.setEarnedMonth(LocalDate.of(2026, 12, 1));
        openCredit.setPayrollPeriodId(openPeriod.getId());
        em.persist(openCredit);
        em.flush();

        assertThat(monthlyReviewBonusService.preview(branch.getId(), YearMonth.of(2026, 12)).maxAllowedReviewPercent())
                .isEqualByComparingTo("8.00");

        assertThatThrownBy(() -> monthlyReviewBonusService.changeTier(
                branch.getId(), 8, 8, new BigDecimal("8.01"), false))
                .isInstanceOf(Tv5ValidationException.class);

        monthlyReviewBonusService.changeTier(branch.getId(), 8, 8, new BigDecimal("8.00"), false);
        assertThat(monthlyReviewBonusService.maximum(branch.getId())).isEqualByComparingTo("8.00");

        // Double-encoded H2 JSON string unwrapping check
        branch.setPayrollReviewTiers("\"[{\\\"minimum\\\":2,\\\"percent\\\":4.50}]\"");
        em.flush();
        assertThat(monthlyReviewBonusService.maximum(branch.getId())).isEqualByComparingTo("4.50");
    }

    @Test
    void adminBadgesReviewBonusControllerHandlesEmptyDbInvalidBranchAndCrud() throws Exception {
        mvc.perform(get("/admin/badges").param("tab", "review-bonus"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Chưa có chi nhánh đang hoạt động để cấu hình thưởng đánh giá tháng.")));

        OffsetDateTime now = OffsetDateTime.now(clock);
        Branch branch = branch("4M1W MVC Branch", now);
        BarberLevel level = level("Senior", 1, BigDecimal.ZERO, "ACTIVE", now);
        Barber barber = barber("Thợ Hải", branch, level, now);
        Customer customer = customer("Khách Lâm", now);
        ServiceCategory cat = category("Cắt", now);
        var svc = service(branch, cat, "Cắt cơ bản", new BigDecimal("100000"), false, now);
        ServiceStage stage = stage(svc, "Cắt", 1, 30, 0, now);
        AppointmentDetail detail = completedDetail(branch, customer, svc, stage, barber, "COMPLETED", now);
        review(detail, new BigDecimal("5.0"), "PUBLISHED", now);
        em.flush();

        mvc.perform(get("/admin/badges").param("tab", "review-bonus").param("branchId", "999999"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Không tìm thấy chi nhánh.")))
                .andExpect(content().string(containsString("Thợ Hải")));

        mvc.perform(post("/admin/badges/review-tiers").with(csrf())
                        .param("branchId", branch.getId().toString())
                        .param("month", "2026-12")
                        .param("minimum", "1")
                        .param("percent", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("failure"));

        mvc.perform(post("/admin/badges/review-tiers").with(csrf())
                        .param("branchId", branch.getId().toString())
                        .param("month", "2026-12")
                        .param("minimum", "1")
                        .param("minRating", "5.01")
                        .param("percent", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("failure"));

        mvc.perform(post("/admin/badges/review-tiers").with(csrf())
                        .param("branchId", branch.getId().toString())
                        .param("month", "2026-12")
                        .param("minimum", "1")
                        .param("minRating", "4.75")
                        .param("percent", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/admin/badges?tab=review-bonus*"))
                .andExpect(flash().attributeExists("notice"));

        mvc.perform(get("/admin/badges")
                        .param("tab", "review-bonus")
                        .param("branchId", branch.getId().toString())
                        .param("month", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("+5%")))
                .andExpect(content().string(containsString("4.75")))
                .andExpect(content().string(containsString("Thợ Hải")));

        mvc.perform(post("/admin/badges/review-tiers").with(csrf())
                        .param("branchId", branch.getId().toString())
                        .param("month", "2026-12")
                        .param("original", "1")
                        .param("originalMinRating", "4.75")
                        .param("minimum", "1")
                        .param("minRating", "4.5")
                        .param("percent", "95"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("failure"));

        mvc.perform(post("/admin/badges/review-tiers").with(csrf())
                        .param("branchId", branch.getId().toString())
                        .param("month", "2026-12")
                        .param("original", "1")
                        .param("originalMinRating", "4.75")
                        .param("remove", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("notice"));

        assertThat(monthlyReviewBonusService.maximum(branch.getId())).isEqualByComparingTo("0.00");

        mvc.perform(get("/admin/reviews"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/admin/badges?tab=review-bonus\"")));

        mvc.perform(get("/admin/payroll").param("branchId", branch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/admin/badges?tab=review-bonus")));
    }

    @Test
    void customAndDecimalStarThresholdsSupportExactComparisonAndMultiTierSelection() throws Exception {
        clock.setInstant(Instant.parse("2026-12-15T03:00:00Z"));
        OffsetDateTime now = OffsetDateTime.now(clock);
        Branch branch = branch("4M1W Custom Stars", now);
        BarberLevel level = level("Stylist", 1, BigDecimal.ZERO, "ACTIVE", now);
        Barber barberLowCombo = barber("Thợ A Combo 4.25", branch, level, now);
        Barber barberMiss = barber("Thợ B Combo 4.00", branch, level, now);
        Barber barberHigh = barber("Thợ C Cao 4.80", branch, level, now);
        Customer customer = customer("Khách Đánh Giá", now);
        ServiceCategory cat = category("Combo", now);
        var combo = service(branch, cat, "Combo Custom", new BigDecimal("200000"), true, now);
        ServiceStage stage1 = stage(combo, "Bước 1", 1, 20, 0, now);
        ServiceStage stage2 = stage(combo, "Bước 2", 2, 20, 0, now);
        var single = service(branch, cat, "Cắt lẻ", new BigDecimal("100000"), false, now);
        ServiceStage singleStage = stage(single, "Cắt", 1, 25, 0, now);
        em.flush();

        assertThatThrownBy(() -> monthlyReviewBonusService.changeTier(
                branch.getId(), null, null, 1, null, new BigDecimal("2.00"), false))
                .isInstanceOf(Tv5ValidationException.class);
        assertThatThrownBy(() -> monthlyReviewBonusService.changeTier(
                branch.getId(), null, null, 1, new BigDecimal("0.99"), new BigDecimal("2.00"), false))
                .isInstanceOf(Tv5ValidationException.class);
        assertThatThrownBy(() -> monthlyReviewBonusService.changeTier(
                branch.getId(), null, null, 1, new BigDecimal("5.01"), new BigDecimal("2.00"), false))
                .isInstanceOf(Tv5ValidationException.class);
        assertThatThrownBy(() -> monthlyReviewBonusService.changeTier(
                branch.getId(), null, null, 1, new BigDecimal("4.125"), new BigDecimal("2.00"), false))
                .isInstanceOf(Tv5ValidationException.class);

        monthlyReviewBonusService.changeTier(
                branch.getId(), null, null, 1, new BigDecimal("4.25"), new BigDecimal("2.50"), false);
        monthlyReviewBonusService.changeTier(
                branch.getId(), null, null, 1, new BigDecimal("4.75"), new BigDecimal("5.50"), false);

        assertThatThrownBy(() -> monthlyReviewBonusService.changeTier(
                branch.getId(), null, null, 1, new BigDecimal("4.25"), new BigDecimal("3.00"), false))
                .isInstanceOf(Tv5ValidationException.class);

        List<AppointmentDetail> comboExact = comboDetails(
                branch, customer, combo, stage1, stage2, barberLowCombo, now.minusDays(2));
        review(comboExact.get(0), new BigDecimal("4.5"), "PUBLISHED", now.minusDays(2));
        review(comboExact.get(1), new BigDecimal("4.0"), "PUBLISHED", now.minusDays(2));

        List<AppointmentDetail> comboBelow = comboDetails(
                branch, customer, combo, stage1, stage2, barberMiss, now.minusDays(1));
        review(comboBelow.get(0), new BigDecimal("4.0"), "PUBLISHED", now.minusDays(1));
        review(comboBelow.get(1), new BigDecimal("4.0"), "PUBLISHED", now.minusDays(1));

        AppointmentDetail highOrder = completedDetail(branch, customer, single, singleStage, barberHigh, "COMPLETED", now.minusHours(3));
        review(highOrder, new BigDecimal("4.8"), "PUBLISHED", now.minusHours(3));
        AppointmentDetail midOrder = completedDetail(branch, customer, single, singleStage, barberHigh, "COMPLETED", now.minusHours(2));
        review(midOrder, new BigDecimal("4.3"), "PUBLISHED", now.minusHours(2));
        em.flush();

        OffsetDateTime from = LocalDate.of(2026, 11, 26).atStartOfDay(ZONE).toOffsetDateTime();
        OffsetDateTime to = LocalDate.of(2026, 12, 26).atStartOfDay(ZONE).toOffsetDateTime();

        assertThat(monthlyReviewBonusService.percent(branch.getId(), barberLowCombo.getId(), from, to))
                .isEqualByComparingTo("2.50");
        assertThat(monthlyReviewBonusService.percent(branch.getId(), barberMiss.getId(), from, to))
                .isEqualByComparingTo("0.00");
        assertThat(monthlyReviewBonusService.percent(branch.getId(), barberHigh.getId(), from, to))
                .isEqualByComparingTo("5.50");

        var preview = monthlyReviewBonusService.preview(branch.getId(), YearMonth.of(2026, 12));
        assertThat(preview.tiers()).containsExactly(
                new MonthlyReviewBonusService.Tier(1, new BigDecimal("4.25"), new BigDecimal("2.50")),
                new MonthlyReviewBonusService.Tier(1, new BigDecimal("4.75"), new BigDecimal("5.50"))
        );
        assertThat(preview.barbers()).anySatisfy(bp -> {
            assertThat(bp.barberId()).isEqualTo(barberLowCombo.getId());
            assertThat(bp.qualifiedOrderCount()).isEqualTo(1L);
            assertThat(bp.evaluatedMinRating()).isEqualByComparingTo("4.25");
            assertThat(bp.matchedMinRating()).isEqualByComparingTo("4.25");
            assertThat(bp.bonusPercent()).isEqualByComparingTo("2.50");
        });
        assertThat(preview.barbers()).anySatisfy(bp -> {
            assertThat(bp.barberId()).isEqualTo(barberHigh.getId());
            assertThat(bp.qualifiedOrderCount()).isEqualTo(1L);
            assertThat(bp.evaluatedMinRating()).isEqualByComparingTo("4.75");
            assertThat(bp.matchedMinRating()).isEqualByComparingTo("4.75");
            assertThat(bp.bonusPercent()).isEqualByComparingTo("5.50");
        });

        mvc.perform(get("/admin/badges")
                        .param("tab", "review-bonus")
                        .param("branchId", branch.getId().toString())
                        .param("month", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ngưỡng sao TB tối thiểu")))
                .andExpect(content().string(containsString("4.25")))
                .andExpect(content().string(containsString("4.75")))
                .andExpect(content().string(containsString("+5,50%")));
    }

    private Branch branch(String name, OffsetDateTime now) {
        Branch b = new Branch();
        b.setName(name);
        b.setAddress("123 Nguyễn Huệ");
        b.setPhone("02838" + UUID.randomUUID().toString().substring(0, 6));
        b.setTimezone("Asia/Ho_Chi_Minh");
        b.setCancellationNoticeMinutes(120);
        b.setStatus("ACTIVE");
        b.setCreatedAt(now);
        b.setUpdatedAt(now);
        em.persist(b);
        return b;
    }

    private Account account(String name, OffsetDateTime now) {
        Account a = new Account();
        a.setFullName(name);
        a.setPhone("09" + UUID.randomUUID().toString().replace("-", "").substring(0, 8));
        a.setEmail(UUID.randomUUID() + "@test.vn");
        a.setPasswordHash("unused-hash");
        a.setStatus("ACTIVE");
        a.setCreatedAt(now);
        a.setUpdatedAt(now);
        em.persist(a);
        return a;
    }

    private BarberLevel level(String name, int rank, BigDecimal bonus, String status, OffsetDateTime now) {
        BarberLevel lvl = new BarberLevel();
        lvl.setName(name + "-" + UUID.randomUUID().toString().substring(0, 4));
        lvl.setRankOrder(rank + (int) (System.nanoTime() % 10000));
        lvl.setCommissionBonusPercent(bonus);
        lvl.setStatus(status);
        lvl.setCreatedAt(now);
        lvl.setUpdatedAt(now);
        em.persist(lvl);
        return lvl;
    }

    private BadgeRule badge(String name, int rank, BigDecimal bonus, String status, OffsetDateTime now) {
        BadgeRule rule = new BadgeRule();
        rule.setName(name + "-" + UUID.randomUUID().toString().substring(0, 4));
        rule.setMinimumReviewCount(1);
        rule.setMinimumAverageRating(new BigDecimal("4.50"));
        rule.setRankOrder(rank + (int) (System.nanoTime() % 10000));
        rule.setCommissionBonusPercent(bonus);
        rule.setStatus(status);
        rule.setCreatedAt(now);
        rule.setUpdatedAt(now);
        em.persist(rule);
        return rule;
    }

    private Barber barber(String name, Branch branch, BarberLevel level, OffsetDateTime now) {
        Barber b = new Barber();
        b.setAccount(account(name, now));
        b.setBranch(branch);
        b.setBarberLevel(level);
        b.setStatus("ACTIVE");
        b.setCreatedAt(now);
        b.setUpdatedAt(now);
        em.persist(b);
        return b;
    }

    private Customer customer(String name, OffsetDateTime now) {
        Customer c = new Customer();
        c.setAccount(account(name, now));
        c.setCreatedAt(now);
        c.setUpdatedAt(now);
        em.persist(c);
        return c;
    }

    private ServiceCategory category(String name, OffsetDateTime now) {
        ServiceCategory cat = new ServiceCategory();
        cat.setName(name + "-" + UUID.randomUUID().toString().substring(0, 4));
        cat.setStatus("ACTIVE");
        cat.setCreatedAt(now);
        cat.setUpdatedAt(now);
        em.persist(cat);
        return cat;
    }

    private com.BarbershopAppointmentBooking.mvc.entity.Service service(
            Branch branch, ServiceCategory cat, String name, BigDecimal price, boolean combo, OffsetDateTime now) {
        var s = new com.BarbershopAppointmentBooking.mvc.entity.Service();
        s.setBranch(branch);
        s.setServiceCategory(cat);
        s.setName(name);
        s.setBasePrice(price);
        s.setIsCombo(combo);
        s.setStatus("ACTIVE");
        s.setCreatedAt(now);
        s.setUpdatedAt(now);
        em.persist(s);
        return s;
    }

    private ServiceStage stage(
            com.BarbershopAppointmentBooking.mvc.entity.Service svc, String name, int seq, int dur, int gap, OffsetDateTime now) {
        ServiceStage st = new ServiceStage();
        st.setService(svc);
        st.setName(name);
        st.setSequenceOrder(seq);
        st.setEstimatedDurationMinutes(dur);
        st.setMinimumGapMinutes(gap);
        st.setIsRequired(true);
        st.setCreatedAt(now);
        st.setUpdatedAt(now);
        em.persist(st);
        return st;
    }

    private void linkSkill(Barber barber, com.BarbershopAppointmentBooking.mvc.entity.Service svc) {
        BarberService link = new BarberService();
        BarberServiceId id = new BarberServiceId();
        id.setBarberId(barber.getId());
        id.setServiceId(svc.getId());
        link.setId(id);
        link.setBarber(barber);
        link.setService(svc);
        em.persist(link);
    }

    private void seedSchedule(Branch branch, Barber barber, LocalDate day, OffsetDateTime now) {
        scheduleService.saveHours(null, new ScheduleRequests.Hours(
                branch.getId(), day.atTime(8, 0), day.atTime(20, 0), "OPEN", null));
        for (short dow = 1; dow <= 7; dow++) {
            ScheduleTemplate tpl = new ScheduleTemplate();
            tpl.setBarber(barber);
            tpl.setDayOfWeek(dow);
            tpl.setStartsLocal(LocalTime.of(8, 0));
            tpl.setEndsLocal(LocalTime.of(20, 0));
            tpl.setType("WORKING");
            tpl.setEffectiveFrom(day.minusDays(5));
            tpl.setEffectiveTo(day.plusDays(30));
            tpl.setStatus("ACTIVE");
            tpl.setCreatedAt(now);
            tpl.setUpdatedAt(now);
            em.persist(tpl);
        }
    }

    private AppointmentDetail completedDetail(
            Branch branch,
            Customer customer,
            com.BarbershopAppointmentBooking.mvc.entity.Service svc,
            ServiceStage stage,
            Barber barber,
            String detailStatus,
            OffsetDateTime now) {
        Appointment appt = new Appointment();
        appt.setAppointmentCode("RB-" + UUID.randomUUID().toString().substring(0, 8));
        appt.setBranch(branch);
        appt.setCustomer(customer);
        appt.setStatus(detailStatus);
        appt.setContactName(customer.getAccount().getFullName());
        appt.setContactPhone("0900111222");
        appt.setCancelNoticeMinutes(120);
        appt.setPolicyAcceptedAt(now);
        appt.setCreatedAt(now);
        appt.setUpdatedAt(now);
        em.persist(appt);

        AppointmentService line = new AppointmentService();
        line.setAppointment(appt);
        line.setService(svc);
        line.setLineNo(1);
        line.setPricingBarber(barber);
        line.setAgreedPrice(svc.getBasePrice());
        line.setServiceNameSnapshot(svc.getName());
        line.setStatus(detailStatus);
        line.setCreatedAt(now);
        line.setUpdatedAt(now);
        em.persist(line);

        AppointmentSchedule schedule = new AppointmentSchedule();
        schedule.setAppointmentService(line);
        schedule.setServiceStage(stage);
        schedule.setStartsAt(now.minusHours(1));
        schedule.setEndsAt(now);
        schedule.setStatus(detailStatus);
        schedule.setCreatedAt(now);
        schedule.setUpdatedAt(now);
        em.persist(schedule);

        AppointmentDetail detail = new AppointmentDetail();
        detail.setAppointmentSchedule(schedule);
        detail.setBarber(barber);
        detail.setTaskDescription(stage.getName());
        detail.setStartsAt(now.minusHours(1));
        detail.setEndsAt(now);
        detail.setStatus(detailStatus);
        detail.setCreatedAt(now);
        detail.setUpdatedAt(now);
        if ("COMPLETED".equals(detailStatus)) {
            detail.setCompletedAt(now);
        }
        em.persist(detail);
        em.flush();
        return detail;
    }

    private List<AppointmentDetail> comboDetails(
            Branch branch,
            Customer customer,
            com.BarbershopAppointmentBooking.mvc.entity.Service svc,
            ServiceStage stage1,
            ServiceStage stage2,
            Barber barber,
            OffsetDateTime now) {
        Appointment appt = new Appointment();
        appt.setAppointmentCode("RB-" + UUID.randomUUID().toString().substring(0, 8));
        appt.setBranch(branch);
        appt.setCustomer(customer);
        appt.setStatus("COMPLETED");
        appt.setContactName(customer.getAccount().getFullName());
        appt.setContactPhone("0900111222");
        appt.setCancelNoticeMinutes(120);
        appt.setPolicyAcceptedAt(now);
        appt.setCreatedAt(now);
        appt.setUpdatedAt(now);
        em.persist(appt);

        AppointmentService line = new AppointmentService();
        line.setAppointment(appt);
        line.setService(svc);
        line.setLineNo(1);
        line.setPricingBarber(barber);
        line.setAgreedPrice(svc.getBasePrice());
        line.setServiceNameSnapshot(svc.getName());
        line.setStatus("COMPLETED");
        line.setCreatedAt(now);
        line.setUpdatedAt(now);
        em.persist(line);

        AppointmentDetail d1 = stageDetail(line, stage1, barber, now.minusHours(2), now.minusHours(1), now);
        AppointmentDetail d2 = stageDetail(line, stage2, barber, now.minusHours(1), now, now);
        em.flush();
        return List.of(d1, d2);
    }

    private AppointmentDetail stageDetail(
            AppointmentService line,
            ServiceStage stage,
            Barber barber,
            OffsetDateTime start,
            OffsetDateTime end,
            OffsetDateTime now) {
        AppointmentSchedule schedule = new AppointmentSchedule();
        schedule.setAppointmentService(line);
        schedule.setServiceStage(stage);
        schedule.setStartsAt(start);
        schedule.setEndsAt(end);
        schedule.setStatus("COMPLETED");
        schedule.setCreatedAt(now);
        schedule.setUpdatedAt(now);
        em.persist(schedule);

        AppointmentDetail detail = new AppointmentDetail();
        detail.setAppointmentSchedule(schedule);
        detail.setBarber(barber);
        detail.setTaskDescription(stage.getName());
        detail.setStartsAt(start);
        detail.setEndsAt(end);
        detail.setStatus("COMPLETED");
        detail.setCreatedAt(now);
        detail.setUpdatedAt(now);
        detail.setCompletedAt(end);
        em.persist(detail);
        return detail;
    }

    private Review review(AppointmentDetail detail, BigDecimal rating, String status, OffsetDateTime createdAt) {
        Review r = new Review();
        r.setAppointmentDetail(detail);
        r.setRating(rating);
        r.setStatus(status);
        r.setCreatedAt(createdAt);
        r.setUpdatedAt(createdAt);
        em.persist(r);
        return r;
    }
}
