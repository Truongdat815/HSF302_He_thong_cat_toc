package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.response.CustomerMetricsDto;
import com.BarbershopAppointmentBooking.mvc.dto.response.ReportViews;
import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Admin;
import com.BarbershopAppointmentBooking.mvc.entity.Appointment;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentService;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BarberPortfolio;
import com.BarbershopAppointmentBooking.mvc.entity.BookingHold;
import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import com.BarbershopAppointmentBooking.mvc.entity.Notification;
import com.BarbershopAppointmentBooking.mvc.entity.Payment;
import com.BarbershopAppointmentBooking.mvc.entity.PaymentAllocation;
import com.BarbershopAppointmentBooking.mvc.entity.PaymentAllocationId;
import com.BarbershopAppointmentBooking.mvc.entity.Review;
import com.BarbershopAppointmentBooking.mvc.entity.Service;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceCategory;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.BarberPortfolioRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BookingHoldRepository;
import com.BarbershopAppointmentBooking.mvc.repository.NotificationRepository;
import com.BarbershopAppointmentBooking.mvc.repository.PaymentAllocationRepository;
import com.BarbershopAppointmentBooking.mvc.repository.PaymentRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ReviewRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ScheduleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:report-metrics-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN") // TV1: trang quản trị/khách cần đăng nhập đúng role
@Transactional
@Import(ReportAndMetricsIntegrationTest.FixedClockConfig.class)
class ReportAndMetricsIntegrationTest {

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock reportTestClock() {
            return Clock.fixed(Instant.parse("2026-12-10T03:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired
    MockMvc mvc;
    @Autowired
    Clock clock;
    @Autowired
    ScheduleRepository store;
    @Autowired
    ReportService reportService;
    @Autowired
    CustomerMetricsService customerMetricsService;
    @Autowired
    PaymentRepository paymentRepository;
    @Autowired
    PaymentAllocationRepository paymentAllocationRepository;
    @Autowired
    BookingHoldRepository bookingHoldRepository;
    @Autowired
    BarberPortfolioRepository barberPortfolioRepository;
    @Autowired
    NotificationRepository notificationRepository;
    @Autowired
    ReviewRepository reviewRepository;

    private ZoneId zone;
    private LocalDate today;
    private Branch branch1;
    private Branch branch2;
    private Barber barber1;
    private Barber barber2;
    private Customer customerReturning;
    private Customer customerNew;
    private Customer customerZero;
    private ServiceCategory cutCategory;
    private ServiceCategory comboCategory;
    private Service cutService;
    private ServiceStage cutStage;
    private Service comboService;
    private ServiceStage comboWashStage;
    private ServiceStage comboCutStage;

    @BeforeEach
    void setup() {
        zone = ZoneId.of("Asia/Ho_Chi_Minh");
        today = LocalDate.now(clock.withZone(zone));

        branch1 = createBranch("Chi nhánh Quận 1", "Asia/Ho_Chi_Minh");
        branch2 = createBranch("Chi nhánh Quận 3", "Asia/Ho_Chi_Minh");

        Admin admin = createAdmin("Quản lý Hùng");
        assertThat(admin.getId()).isNotNull();

        barber1 = createBarber("Nguyễn Minh Tuấn", branch1);
        barber2 = createBarber("Trần Đức Hoàng", branch2);

        customerReturning = createCustomer("Anh Hoàng Nam");
        customerNew = createCustomer("Anh Duy Khôi");
        customerZero = createCustomer("Anh Khách Mới");

        cutCategory = createCategory("Cắt tóc thiết kế");
        comboCategory = createCategory("Gói Combo VIP");

        cutService = createService(branch1, cutCategory, "Cắt Classic", new BigDecimal("100000"), false);
        cutStage = createStage(cutService, "Cắt tạo kiểu", 1, 30);

        comboService = createService(branch1, comboCategory, "Combo Gentleman", new BigDecimal("200000"), true);
        comboWashStage = createStage(comboService, "Gội thư giãn", 1, 15);
        comboCutStage = createStage(comboService, "Cắt & tạo kiểu VIP", 2, 45);
        store.flush();
    }

    @Test
    void avoidsBr13DoubleCountingOnMultiStageAppointmentsAndReconcilesCategoryRevenue() {
        OffsetDateTime todayAt10 = atLocal(today, 10, 0);
        OffsetDateTime todayAt17 = atLocal(today, 17, 0);
        OffsetDateTime priorMonthAt10 = atLocal(today.minusMonths(1), 10, 0);

        Appointment priorAppt = createAppointment(
                branch1, customerReturning, "COMPLETED", priorMonthAt10,
                List.of(new LineSpec(cutService, barber1, new BigDecimal("100000"), "COMPLETED",
                        List.of(new StageSpec(cutStage, barber1, priorMonthAt10, 30, "COMPLETED")))));

        Payment priorCol = savePayment(priorAppt, null, new BigDecimal("200000"), "COLLECTION", "SUCCEEDED", priorMonthAt10);
        allocate(priorCol, appointmentLines(priorAppt).get(0), new BigDecimal("200000"));

        Appointment multiStageAppt = createAppointment(
                branch1, customerReturning, "COMPLETED", todayAt17,
                List.of(
                        new LineSpec(cutService, barber1, new BigDecimal("100000"), "COMPLETED",
                                List.of(new StageSpec(cutStage, barber1, todayAt17, 30, "COMPLETED"))),
                        new LineSpec(comboService, barber1, new BigDecimal("200000"), "COMPLETED",
                                List.of(
                                        new StageSpec(comboWashStage, barber1, todayAt17.plusMinutes(30), 15, "COMPLETED"),
                                        new StageSpec(comboCutStage, barber1, todayAt17.plusMinutes(45), 45, "COMPLETED")))));

        List<AppointmentService> multiLines = appointmentLines(multiStageAppt);
        AppointmentService cutLine = multiLines.get(0);
        AppointmentService comboLine = multiLines.get(1);

        Payment col1 = savePayment(multiStageAppt, null, new BigDecimal("100000"), "COLLECTION", "SUCCEEDED", todayAt17);
        allocate(col1, cutLine, new BigDecimal("100000"));

        Payment col2 = savePayment(multiStageAppt, null, new BigDecimal("200000"), "COLLECTION", "SUCCEEDED", todayAt17.plusMinutes(10));
        allocate(col2, comboLine, new BigDecimal("200000"));

        Payment refund = savePayment(multiStageAppt, col2, new BigDecimal("50000"), "REFUND", "SUCCEEDED", todayAt17.plusMinutes(20));
        allocate(refund, comboLine, new BigDecimal("50000"));

        List<AppointmentDetail> multiDetails = store.query(
                AppointmentDetail.class,
                "from AppointmentDetail d where d.appointmentSchedule.appointmentService.appointment.id = :id order by d.id asc",
                "id", multiStageAppt.getId());
        assertThat(multiDetails).hasSize(3);
        saveReview(multiDetails.get(0), (short) 5);

        ReportViews.ReportView report = reportService.getReport(today.withDayOfMonth(1), today, null, branch1.getId());
        assertThat(report.totalCollected()).isEqualByComparingTo("300000");
        assertThat(report.totalRefunded()).isEqualByComparingTo("50000");
        assertThat(report.netRevenue()).isEqualByComparingTo("250000");
        assertThat(report.paidAppointmentCount()).isEqualTo(1L);
        assertThat(report.averageOrderValue()).isEqualByComparingTo("250000");
        assertThat(report.comboSharePercent()).isEqualByComparingTo("100.0");

        BigDecimal categorySum = report.categoryRevenues().stream()
                .map(ReportViews.CategoryRevenueRow::netRevenue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(categorySum).isEqualByComparingTo(report.netRevenue());
        assertThat(report.categoryRevenues()).extracting(ReportViews.CategoryRevenueRow::categoryName)
                .containsExactly("Gói Combo VIP", "Cắt tóc thiết kế");
        assertThat(report.categoryRevenues().get(0).netRevenue()).isEqualByComparingTo("150000");
        assertThat(report.categoryRevenues().get(1).netRevenue()).isEqualByComparingTo("100000");

        assertThat(report.topBarbers()).hasSize(1);
        assertThat(report.topBarbers().get(0).completedAppointments()).isEqualTo(1L);
        assertThat(report.topBarbers().get(0).netRevenue()).isEqualByComparingTo("250000");

        ReportViews.DashboardView dashboard = reportService.getDashboard(branch1.getId());
        assertThat(dashboard.todayAppointmentsCount()).isEqualTo(1L);
        assertThat(dashboard.monthlyNetRevenue()).isEqualByComparingTo("250000");
        assertThat(dashboard.prevMonthlyNetRevenue()).isEqualByComparingTo("200000");
        assertThat(dashboard.momGrowthPercent()).isEqualByComparingTo("25.0");
        assertThat(dashboard.sevenDayTotalCount()).isEqualTo(1L);
        assertThat(dashboard.topBarbers()).hasSize(1);
        assertThat(dashboard.topBarbers().get(0).completedAppointments()).isEqualTo(1L);
        assertThat(dashboard.recentAppointments()).hasSize(2);
        assertThat(dashboard.recentAppointments().get(0).netPaid()).isEqualByComparingTo("250000");
    }

    @Test
    void computesReturningCustomerRateCompletionCancelRatesPeakHoursAndAlerts() {
        OffsetDateTime priorVisit = atLocal(today.minusDays(5), 10, 0);
        createAppointment(
                branch1, customerReturning, "COMPLETED", priorVisit,
                List.of(new LineSpec(cutService, barber1, new BigDecimal("100000"), "COMPLETED",
                        List.of(new StageSpec(cutStage, barber1, priorVisit, 30, "COMPLETED")))));

        OffsetDateTime todayAt17 = atLocal(today, 17, 0);
        Appointment returningCurrent = createAppointment(
                branch1, customerReturning, "COMPLETED", todayAt17,
                List.of(new LineSpec(cutService, barber1, new BigDecimal("100000"), "COMPLETED",
                        List.of(new StageSpec(cutStage, barber1, todayAt17, 30, "COMPLETED")))));

        OffsetDateTime todayAt1730 = atLocal(today, 17, 30);
        Appointment confirmedHoldAppt = createAppointment(
                branch1, customerNew, "CONFIRMED", todayAt1730,
                List.of(new LineSpec(comboService, barber1, new BigDecimal("200000"), "CONFIRMED",
                        List.of(new StageSpec(comboWashStage, barber1, todayAt1730, 15, "CONFIRMED")))));
        createBookingHold(confirmedHoldAppt, new BigDecimal("50000"), "WAITING");

        OffsetDateTime todayAt11 = atLocal(today, 11, 0);
        createAppointment(
                branch1, customerNew, "CANCELLED", todayAt11,
                List.of(new LineSpec(cutService, barber1, new BigDecimal("100000"), "CANCELLED",
                        List.of(new StageSpec(cutStage, barber1, todayAt11, 30, "CANCELLED")))));

        OffsetDateTime todayAt14 = atLocal(today, 14, 0);
        Appointment noShowAppt = createAppointment(
                branch1, customerNew, "NO_SHOW", todayAt14,
                List.of(new LineSpec(cutService, barber1, new BigDecimal("100000"), "PENDING",
                        List.of(new StageSpec(cutStage, barber1, todayAt14, 30, "PENDING")))));

        createDraftPortfolio(barber1);
        AppointmentSchedule firstSchedule = store.query(
                AppointmentSchedule.class,
                "from AppointmentSchedule s where s.appointmentService.appointment.id = :id",
                "id", noShowAppt.getId()).get(0);
        createNotification(firstSchedule, "PENDING");
        createNotification(firstSchedule, "FAILED");

        ReportViews.ReportView report = reportService.getReport(today, today, null, branch1.getId());
        assertThat(report.totalAppointments()).isEqualTo(4L);
        assertThat(report.completedCount()).isEqualTo(1L);
        assertThat(report.confirmedCount()).isEqualTo(1L);
        assertThat(report.cancelledCount()).isEqualTo(1L);
        assertThat(report.noShowCount()).isEqualTo(1L);
        assertThat(report.completionRate()).isEqualByComparingTo("25.0");
        assertThat(report.cancellationRate()).isEqualByComparingTo("25.0");
        assertThat(report.activeCustomerCount()).isEqualTo(2L);
        assertThat(report.returningCustomerCount()).isEqualTo(1L);
        assertThat(report.returningCustomerRate()).isEqualByComparingTo("50.0");

        ReportViews.PeakHourBucket hour17 = report.peakHours().stream()
                .filter(b -> b.hour() == 17)
                .findFirst()
                .orElseThrow();
        assertThat(hour17.appointmentCount()).isEqualTo(2L);
        assertThat(hour17.peak()).isTrue();
        assertThat(report.peakHourSummary()).contains("17:00");

        ReportViews.DashboardView dashboard = reportService.getDashboard(branch1.getId());
        assertThat(dashboard.waitingHoldsCount()).isEqualTo(1L);
        assertThat(dashboard.unpaidCompletedCount()).isEqualTo(2L);
        assertThat(dashboard.firstUnpaidCompletedAppointmentId()).isEqualTo(returningCurrent.getId());
        assertThat(dashboard.draftPortfolioCount()).isEqualTo(1L);
        assertThat(dashboard.pendingNotificationCount()).isEqualTo(1L);
        assertThat(dashboard.failedNotificationCount()).isEqualTo(1L);
    }

    @Test
    void computesCustomerMetricsSingleAndBatchWithoutDoubleCounting() {
        OffsetDateTime t1 = atLocal(today.minusDays(2), 9, 0);
        OffsetDateTime t2 = atLocal(today, 14, 0);

        Appointment completedMultiStage = createAppointment(
                branch1, customerReturning, "COMPLETED", t1,
                List.of(
                        new LineSpec(cutService, barber1, new BigDecimal("100000"), "COMPLETED",
                                List.of(new StageSpec(cutStage, barber1, t1, 30, "COMPLETED"))),
                        new LineSpec(comboService, barber1, new BigDecimal("200000"), "COMPLETED",
                                List.of(
                                        new StageSpec(comboWashStage, barber1, t1.plusMinutes(30), 15, "COMPLETED"),
                                        new StageSpec(comboCutStage, barber1, t1.plusMinutes(45), 45, "COMPLETED")))));
        List<AppointmentService> lines = appointmentLines(completedMultiStage);
        Payment c1 = savePayment(completedMultiStage, null, new BigDecimal("100000"), "COLLECTION", "SUCCEEDED", t1);
        allocate(c1, lines.get(0), new BigDecimal("100000"));
        Payment c2 = savePayment(completedMultiStage, null, new BigDecimal("200000"), "COLLECTION", "SUCCEEDED", t1.plusMinutes(5));
        allocate(c2, lines.get(1), new BigDecimal("200000"));
        Payment r1 = savePayment(completedMultiStage, c2, new BigDecimal("50000"), "REFUND", "SUCCEEDED", t1.plusMinutes(10));
        allocate(r1, lines.get(1), new BigDecimal("50000"));

        createAppointment(
                branch1, customerReturning, "CANCELLED", t2,
                List.of(new LineSpec(cutService, barber1, new BigDecimal("100000"), "CANCELLED",
                        List.of(new StageSpec(cutStage, barber1, t2, 30, "CANCELLED")))));

        Appointment confirmedOnly = createAppointment(
                branch1, customerNew, "CONFIRMED", t2,
                List.of(new LineSpec(cutService, barber1, new BigDecimal("100000"), "CONFIRMED",
                        List.of(new StageSpec(cutStage, barber1, t2, 30, "CONFIRMED")))));
        Payment deposit = savePayment(confirmedOnly, null, new BigDecimal("50000"), "COLLECTION", "SUCCEEDED", t2);
        allocate(deposit, appointmentLines(confirmedOnly).get(0), new BigDecimal("50000"));

        CustomerMetricsDto singleReturning = customerMetricsService.getVisitAndSpend(customerReturning.getId());
        assertThat(singleReturning.visitCount()).isEqualTo(1L);
        assertThat(singleReturning.netSpend()).isEqualByComparingTo("250000");
        assertThat(singleReturning.lastVisitAt()).isNotNull();

        CustomerMetricsDto singleZero = customerMetricsService.getVisitAndSpend(customerZero.getId());
        assertThat(singleZero.visitCount()).isZero();
        assertThat(singleZero.netSpend()).isEqualByComparingTo("0");
        assertThat(singleZero.lastVisitAt()).isNull();

        Map<Long, CustomerMetricsDto> batch = customerMetricsService.getVisitAndSpendForCustomers(
                List.of(customerReturning.getId(), customerNew.getId(), customerZero.getId()));
        assertThat(batch).hasSize(3);
        assertThat(batch.get(customerReturning.getId()).visitCount()).isEqualTo(1L);
        assertThat(batch.get(customerReturning.getId()).netSpend()).isEqualByComparingTo("250000");
        assertThat(batch.get(customerNew.getId()).visitCount()).isZero();
        assertThat(batch.get(customerNew.getId()).netSpend()).isEqualByComparingTo("50000");
        assertThat(batch.get(customerZero.getId()).visitCount()).isZero();
        assertThat(batch.get(customerZero.getId()).netSpend()).isEqualByComparingTo("0");
        assertThat(customerMetricsService.getVisitAndSpendForCustomers(List.of())).isEmpty();
    }

    @Test
    void rejectsInvalidRangeAndHandlesEmptyPeriodSafely() {
        assertThrows(Tv5ValidationException.class,
                () -> reportService.getReport(today, today.minusDays(1), null, null));

        ReportViews.ReportView emptyReport = reportService.getReport(
                LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31), null, branch2.getId());
        assertThat(emptyReport.netRevenue()).isEqualByComparingTo("0");
        assertThat(emptyReport.averageOrderValue()).isEqualByComparingTo("0");
        assertThat(emptyReport.comboSharePercent()).isEqualByComparingTo("0");
        assertThat(emptyReport.completionRate()).isEqualByComparingTo("0");
        assertThat(emptyReport.cancellationRate()).isEqualByComparingTo("0");
        assertThat(emptyReport.returningCustomerRate()).isEqualByComparingTo("0");
        assertThat(emptyReport.categoryRevenues()).isEmpty();
        assertThat(emptyReport.topServices()).isEmpty();
        assertThat(emptyReport.topBarbers()).isEmpty();
        assertThat(emptyReport.peakHours()).hasSize(14);
        assertThat(emptyReport.peakHours()).allMatch(bucket -> bucket.appointmentCount() == 0L && !bucket.peak());

        ReportViews.DashboardView emptyBranchDashboard = reportService.getDashboard(branch2.getId());
        assertThat(emptyBranchDashboard.todayAppointmentsCount()).isZero();
        assertThat(emptyBranchDashboard.monthlyNetRevenue()).isEqualByComparingTo("0");
        assertThat(emptyBranchDashboard.momGrowthPercent()).isNull();
        assertThat(emptyBranchDashboard.completionRate30d()).isEqualByComparingTo("0");
        assertThat(emptyBranchDashboard.cancellationRate30d()).isEqualByComparingTo("0");
        assertThat(emptyBranchDashboard.sevenDayTrend()).hasSize(7);
        assertThat(emptyBranchDashboard.recentAppointments()).isEmpty();
    }

    @Test
    void rendersDashboardAndReportsMvcRoutesCleanly() throws Exception {
        OffsetDateTime todayAt15 = atLocal(today, 15, 0);
        Appointment appt = createAppointment(
                branch1, customerReturning, "COMPLETED", todayAt15,
                List.of(new LineSpec(cutService, barber1, new BigDecimal("100000"), "COMPLETED",
                        List.of(new StageSpec(cutStage, barber1, todayAt15, 30, "COMPLETED")))));
        Payment col = savePayment(appt, null, new BigDecimal("100000"), "COLLECTION", "SUCCEEDED", todayAt15);
        allocate(col, appointmentLines(appt).get(0), new BigDecimal("100000"));

        mvc.perform(get("/admin/dashboard").param("branchId", branch1.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"))
                .andExpect(model().attributeExists("dashboard", "adminDisplayName"))
                .andExpect(content().string(containsString("Quản lý Hùng")))
                .andExpect(content().string(containsString("100.000đ")))
                .andExpect(content().string(containsString("/admin/payments?appointmentId=" + appt.getId())))
                .andExpect(content().string(not(containsString("demo-mock.js"))))
                .andExpect(content().string(not(containsString("../../static/"))));

        mvc.perform(get("/admin/dashboard.html"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"));

        mvc.perform(get("/admin/reports")
                        .param("preset", "7d")
                        .param("branchId", branch1.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/reports"))
                .andExpect(model().attributeExists("report", "adminDisplayName"))
                .andExpect(content().string(containsString("100.000đ")))
                .andExpect(content().string(not(containsString("demo-mock.js"))))
                .andExpect(content().string(not(containsString("../../static/"))));

        mvc.perform(get("/admin/reports.html"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/reports"));

        mvc.perform(get("/admin/reports")
                        .param("from", "2026-12-20")
                        .param("to", "2026-12-10"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/reports"))
                .andExpect(model().attribute("failure", containsString("Ngày bắt đầu không được sau ngày kết thúc.")))
                .andExpect(content().string(containsString("Ngày bắt đầu không được sau ngày kết thúc.")));

        mvc.perform(get("/admin/reports").param("from", "invalid-date"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/reports"))
                .andExpect(model().attributeExists("failure"));

        mvc.perform(get("/admin/dashboard").param("branchId", "999999"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"))
                .andExpect(model().attributeExists("failure"));
    }

    private <T> T stamped(T entity) {
        return stampedAt(entity, OffsetDateTime.now(clock));
    }

    private <T> T stampedAt(T entity, OffsetDateTime at) {
        BeanWrapperImpl wrapper = new BeanWrapperImpl(entity);
        if (wrapper.isWritableProperty("createdAt")) {
            wrapper.setPropertyValue("createdAt", at);
        }
        if (wrapper.isWritableProperty("updatedAt")) {
            wrapper.setPropertyValue("updatedAt", at);
        }
        return entity;
    }

    private OffsetDateTime atLocal(LocalDate date, int hour, int minute) {
        return date.atTime(hour, minute).atZone(zone).toOffsetDateTime();
    }

    private Account createAccount(String fullName) {
        Account account = stamped(new Account());
        account.setFullName(fullName);
        account.setPhone(UUID.randomUUID().toString().substring(0, 15));
        account.setPasswordHash("test-hash");
        account.setStatus("ACTIVE");
        return store.save(account);
    }

    private Branch createBranch(String name, String timezone) {
        Branch branch = stamped(new Branch());
        branch.setName(name);
        branch.setAddress("123 Đường Test");
        branch.setPhone(UUID.randomUUID().toString().substring(0, 12));
        branch.setTimezone(timezone);
        branch.setCancellationNoticeMinutes(120);
        branch.setStatus("ACTIVE");
        return store.save(branch);
    }

    private Admin createAdmin(String name) {
        Admin admin = stamped(new Admin());
        admin.setAccount(createAccount(name));
        return store.save(admin);
    }

    private Barber createBarber(String name, Branch branch) {
        Barber barber = stamped(new Barber());
        barber.setAccount(createAccount(name));
        barber.setBranch(branch);
        barber.setStatus("ACTIVE");
        return store.save(barber);
    }

    private Customer createCustomer(String name) {
        Customer customer = stamped(new Customer());
        customer.setAccount(createAccount(name));
        return store.save(customer);
    }

    private ServiceCategory createCategory(String name) {
        ServiceCategory category = stamped(new ServiceCategory());
        category.setName(name);
        category.setStatus("ACTIVE");
        return store.save(category);
    }

    private Service createService(Branch branch, ServiceCategory category, String name, BigDecimal price, boolean combo) {
        Service service = stamped(new Service());
        service.setBranch(branch);
        service.setServiceCategory(category);
        service.setName(name);
        service.setBasePrice(price);
        service.setIsCombo(combo);
        service.setStatus("ACTIVE");
        return store.save(service);
    }

    private ServiceStage createStage(Service service, String name, int seq, int durationMinutes) {
        ServiceStage stage = stamped(new ServiceStage());
        stage.setService(service);
        stage.setName(name);
        stage.setSequenceOrder(seq);
        stage.setEstimatedDurationMinutes(durationMinutes);
        stage.setMinimumGapMinutes(0);
        stage.setIsRequired(true);
        return store.save(stage);
    }

    private Appointment createAppointment(Branch branch,
                                          Customer customer,
                                          String status,
                                          OffsetDateTime createdAt,
                                          List<LineSpec> lines) {
        Appointment appointment = stampedAt(new Appointment(), createdAt);
        appointment.setAppointmentCode("BH-" + UUID.randomUUID().toString().substring(0, 8));
        appointment.setBranch(branch);
        appointment.setCustomer(customer);
        appointment.setStatus(status);
        appointment.setContactName(customer.getAccount().getFullName());
        appointment.setContactPhone(customer.getAccount().getPhone());
        appointment.setCancelNoticeMinutes(120);
        appointment.setPolicyAcceptedAt(createdAt);
        store.save(appointment);

        int lineNo = 1;
        for (LineSpec lineSpec : lines) {
            AppointmentService appService = stampedAt(new AppointmentService(), createdAt);
            appService.setAppointment(appointment);
            appService.setService(lineSpec.service());
            appService.setLineNo(lineNo++);
            appService.setPricingBarber(lineSpec.pricingBarber());
            appService.setAgreedPrice(lineSpec.agreedPrice());
            appService.setServiceNameSnapshot(lineSpec.service().getName());
            appService.setStatus(lineSpec.status());
            store.save(appService);

            for (StageSpec stageSpec : lineSpec.stages()) {
                AppointmentSchedule schedule = stampedAt(new AppointmentSchedule(), createdAt);
                schedule.setAppointmentService(appService);
                schedule.setServiceStage(stageSpec.stage());
                schedule.setStartsAt(stageSpec.startsAt());
                schedule.setEndsAt(stageSpec.startsAt().plusMinutes(stageSpec.durationMinutes()));
                schedule.setStatus(stageSpec.status());
                store.save(schedule);

                AppointmentDetail detail = stampedAt(new AppointmentDetail(), createdAt);
                detail.setAppointmentSchedule(schedule);
                detail.setBarber(stageSpec.barber());
                detail.setTaskDescription(stageSpec.stage().getName());
                detail.setStartsAt(schedule.getStartsAt());
                detail.setEndsAt(schedule.getEndsAt());
                detail.setStatus(stageSpec.status());
                store.save(detail);
            }
        }
        store.flush();
        return appointment;
    }

    private List<AppointmentService> appointmentLines(Appointment appointment) {
        return store.query(
                AppointmentService.class,
                "from AppointmentService s where s.appointment.id = :id order by s.lineNo asc",
                "id", appointment.getId());
    }

    private Payment savePayment(Appointment appointment,
                                Payment originalPayment,
                                BigDecimal amount,
                                String type,
                                String status,
                                OffsetDateTime paidAt) {
        Payment payment = stampedAt(new Payment(), paidAt);
        payment.setAppointment(appointment);
        payment.setOriginalPayment(originalPayment);
        payment.setAmount(amount);
        payment.setMethod("CASH");
        payment.setType(type);
        payment.setStatus(status);
        payment.setIdempotencyKey(UUID.randomUUID().toString());
        payment.setPaidAt(paidAt);
        return paymentRepository.saveAndFlush(payment);
    }

    private void allocate(Payment payment, AppointmentService appService, BigDecimal amount) {
        PaymentAllocation allocation = new PaymentAllocation();
        PaymentAllocationId id = new PaymentAllocationId();
        id.setPaymentId(payment.getId());
        id.setAppointmentServiceId(appService.getId());
        allocation.setId(id);
        allocation.setPayment(payment);
        allocation.setAppointmentService(appService);
        allocation.setAmount(amount);
        paymentAllocationRepository.saveAndFlush(allocation);
    }

    private void saveReview(AppointmentDetail detail, short rating) {
        Review review = stamped(new Review());
        review.setAppointmentDetail(detail);
        review.setRating(rating);
        review.setComment("Rất hài lòng");
        review.setStatus("PUBLISHED");
        reviewRepository.saveAndFlush(review);
    }

    private void createBookingHold(Appointment appointment, BigDecimal requiredAmount, String status) {
        BookingHold hold = new BookingHold();
        hold.setAppointment(appointment);
        hold.setRequiredAmount(requiredAmount);
        hold.setCreatedAt(OffsetDateTime.now(clock));
        hold.setExpiresAt(OffsetDateTime.now(clock).plusMinutes(30));
        hold.setStatus(status);
        bookingHoldRepository.saveAndFlush(hold);
    }

    private void createDraftPortfolio(Barber barber) {
        BarberPortfolio portfolio = stamped(new BarberPortfolio());
        portfolio.setBarber(barber);
        portfolio.setTitle("Fade classic");
        portfolio.setImageUrl("/img/portfolio-sample.jpg");
        portfolio.setSortOrder(0);
        portfolio.setStatus("DRAFT");
        barberPortfolioRepository.saveAndFlush(portfolio);
    }

    private void createNotification(AppointmentSchedule schedule, String status) {
        Notification notification = stamped(new Notification());
        notification.setAppointmentSchedule(schedule);
        notification.setChannel("EMAIL");
        notification.setType("CONFIRMED");
        notification.setDestination("khach@example.com");
        notification.setPayload("{\"test\":true}");
        notification.setScheduledAt(OffsetDateTime.now(clock));
        notification.setStatus(status);
        notification.setAttemptCount("FAILED".equals(status) ? 3 : 0);
        notification.setIdempotencyKey(UUID.randomUUID().toString());
        notificationRepository.saveAndFlush(notification);
    }

    private record StageSpec(ServiceStage stage, Barber barber, OffsetDateTime startsAt, int durationMinutes, String status) {
    }

    private record LineSpec(Service service, Barber pricingBarber, BigDecimal agreedPrice, String status,
                            List<StageSpec> stages) {
    }
}
