package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.NotificationDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.CancelRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.PaymentAllocationLineForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.PaymentCollectionForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.PaymentRefundForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ScheduleRequests;
import com.BarbershopAppointmentBooking.mvc.dto.response.NotificationViews;
import com.BarbershopAppointmentBooking.mvc.dto.response.PaymentViews;
import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Admin;
import com.BarbershopAppointmentBooking.mvc.entity.Appointment;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentService;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BarberService;
import com.BarbershopAppointmentBooking.mvc.entity.BarberServiceId;
import com.BarbershopAppointmentBooking.mvc.entity.BookingHold;
import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import com.BarbershopAppointmentBooking.mvc.entity.Notification;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceCategory;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.BookingHoldRepository;
import com.BarbershopAppointmentBooking.mvc.repository.NotificationRepository;
import com.BarbershopAppointmentBooking.mvc.repository.PaymentRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanWrapperImpl;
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
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pay-ntf-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN") // TV1: trang quản trị/khách cần đăng nhập đúng role
@Transactional
@Import(PaymentAndNotificationIntegrationTest.MutableClockConfig.class)
class PaymentAndNotificationIntegrationTest {
    private static final Instant BASE_INSTANT = Instant.parse("2026-12-09T02:00:00Z");

    @TestConfiguration
    static class MutableClockConfig {
        static final AtomicReference<Instant> NOW = new AtomicReference<>(BASE_INSTANT);

        @Bean
        @Primary
        Clock testClock() {
            return new Clock() {
                @Override
                public ZoneId getZone() {
                    return ZoneOffset.UTC;
                }

                @Override
                public Clock withZone(ZoneId zone) {
                    return Clock.fixed(NOW.get(), zone);
                }

                @Override
                public Instant instant() {
                    return NOW.get();
                }
            };
        }
    }

    @Autowired MockMvc mvc;
    @Autowired ScheduleService scheduleService;
    @Autowired BookingService bookingService;
    @Autowired PaymentService paymentService;
    @Autowired NotificationService notificationService;
    @Autowired PaymentRepository paymentRepository;
    @Autowired BookingHoldRepository bookingHoldRepository;
    @Autowired NotificationRepository notificationRepository;
    @Autowired ObjectMapper objectMapper;
    @Autowired EntityManager em;
    @Autowired Clock clock;

    private Branch branch;
    private Barber barber;
    private Customer customerWithEmail;
    private Customer customerPhoneOnly;
    private com.BarbershopAppointmentBooking.mvc.entity.Service serviceCut;
    private com.BarbershopAppointmentBooking.mvc.entity.Service serviceWash;
    private ServiceStage stageCut;
    private ServiceStage stageWash;
    private final LocalDate bookingDate = LocalDate.of(2026, 12, 10);

    @BeforeEach
    void setup() {
        MutableClockConfig.NOW.set(BASE_INSTANT);

        branch = em.find(Branch.class, scheduleService.saveBranch(null,
                new ScheduleRequests.BranchInput("4M1W Q1", "123 Lê Lợi", "0901111222", "q1@4m1w.vn", "Asia/Ho_Chi_Minh", 120)).getId());

        Admin admin = stamped(new Admin());
        admin.setAccount(account("Admin Pay", null));
        persist(admin);

        barber = stamped(new Barber());
        barber.setAccount(account("Thợ Tuấn", null));
        barber.setBranch(branch);
        barber.setStatus("ACTIVE");
        persist(barber);

        customerWithEmail = stamped(new Customer());
        customerWithEmail.setAccount(account("Nguyễn Văn A", "khach.a@example.com"));
        persist(customerWithEmail);

        customerPhoneOnly = stamped(new Customer());
        customerPhoneOnly.setAccount(account("Trần Văn B", null));
        persist(customerPhoneOnly);

        ServiceCategory category = stamped(new ServiceCategory());
        category.setName("Cắt & Gội");
        category.setStatus("ACTIVE");
        persist(category);

        serviceCut = createService(category, "Cắt tóc nam", "100000", 30);
        stageCut = createStage(serviceCut, "Cắt tạo kiểu", 30);

        serviceWash = createService(category, "Gội thư giãn", "50000", 30);
        stageWash = createStage(serviceWash, "Gội massage", 30);

        em.flush();

        scheduleService.saveHours(null, new ScheduleRequests.Hours(
                branch.getId(), bookingDate.atTime(8, 0), bookingDate.atTime(20, 0), "OPEN", null));
        scheduleService.replaceRoster(new ScheduleRequests.Roster(
                barber.getId(), bookingDate, bookingDate,
                List.of(new ScheduleRequests.Shift(
                        bookingDate.getDayOfWeek().getValue(),
                        LocalTime.of(8, 0),
                        LocalTime.of(18, 0),
                        "WORKING"))));
        em.flush();
    }

    private <T> T stamped(T entity) {
        var wrapper = new BeanWrapperImpl(entity);
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (wrapper.isWritableProperty("createdAt")) wrapper.setPropertyValue("createdAt", now);
        if (wrapper.isWritableProperty("updatedAt")) wrapper.setPropertyValue("updatedAt", now);
        return entity;
    }

    private Account account(String fullName, String email) {
        Account a = stamped(new Account());
        a.setFullName(fullName);
        a.setPhone("09" + UUID.randomUUID().toString().replace("-", "").substring(0, 8));
        a.setEmail(email);
        a.setPasswordHash("test-hash");
        a.setStatus("ACTIVE");
        return persist(a);
    }

    private com.BarbershopAppointmentBooking.mvc.entity.Service createService(ServiceCategory category,
                                                                               String name,
                                                                               String price,
                                                                               int duration) {
        var svc = stamped(new com.BarbershopAppointmentBooking.mvc.entity.Service());
        svc.setBranch(branch);
        svc.setServiceCategory(category);
        svc.setName(name);
        svc.setBasePrice(new BigDecimal(price));
        svc.setIsCombo(false);
        svc.setStatus("ACTIVE");
        return persist(svc);
    }

    private ServiceStage createStage(com.BarbershopAppointmentBooking.mvc.entity.Service svc, String name, int minutes) {
        ServiceStage stage = stamped(new ServiceStage());
        stage.setService(svc);
        stage.setName(name);
        stage.setSequenceOrder(1);
        stage.setEstimatedDurationMinutes(minutes);
        stage.setMinimumGapMinutes(0);
        stage.setIsRequired(true);
        persist(stage);
        em.flush();

        BarberService skill = new BarberService();
        BarberServiceId id = new BarberServiceId();
        id.setBarberId(barber.getId());
        id.setServiceId(svc.getId());
        skill.setId(id);
        skill.setBarber(barber);
        skill.setService(svc);
        persist(skill);
        return stage;
    }

    private record BookingFixture(
            Appointment appointment,
            AppointmentService line1,
            AppointmentService line2,
            AppointmentSchedule schedule1,
            AppointmentSchedule schedule2
    ) {}

    private OffsetDateTime at(String hhmm) {
        return bookingDate.atTime(LocalTime.parse(hhmm))
                .atZone(ZoneId.of(branch.getTimezone()))
                .toOffsetDateTime();
    }

    private BookingFixture createTwoLineBooking(Customer customer, String start1, String start2, boolean reserveLocks) {
        Appointment appt = stamped(new Appointment());
        appt.setAppointmentCode("BH-TEST-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        appt.setBranch(branch);
        appt.setCustomer(customer);
        appt.setStatus("PENDING");
        appt.setContactName(customer.getAccount().getFullName());
        appt.setContactPhone(customer.getAccount().getPhone());
        appt.setCancelNoticeMinutes(120);
        appt.setPolicyAcceptedAt(OffsetDateTime.now(clock));
        persist(appt);

        AppointmentService line1 = stamped(new AppointmentService());
        line1.setAppointment(appt);
        line1.setService(serviceCut);
        line1.setLineNo(1);
        line1.setPricingBarber(barber);
        line1.setAgreedPrice(new BigDecimal("100000.00"));
        line1.setServiceNameSnapshot("Cắt tóc nam");
        line1.setStatus("PENDING");
        persist(line1);

        AppointmentService line2 = stamped(new AppointmentService());
        line2.setAppointment(appt);
        line2.setService(serviceWash);
        line2.setLineNo(2);
        line2.setPricingBarber(barber);
        line2.setAgreedPrice(new BigDecimal("50000.00"));
        line2.setServiceNameSnapshot("Gội thư giãn");
        line2.setStatus("PENDING");
        persist(line2);

        AppointmentSchedule sch1 = stamped(new AppointmentSchedule());
        sch1.setAppointmentService(line1);
        sch1.setServiceStage(stageCut);
        sch1.setStartsAt(at(start1));
        sch1.setEndsAt(at(start1).plusMinutes(30));
        sch1.setStatus("PENDING");
        persist(sch1);

        AppointmentDetail det1 = stamped(new AppointmentDetail());
        det1.setAppointmentSchedule(sch1);
        det1.setBarber(barber);
        det1.setTaskDescription("Cắt");
        det1.setStartsAt(sch1.getStartsAt());
        det1.setEndsAt(sch1.getEndsAt());
        det1.setStatus("PENDING");
        persist(det1);

        AppointmentSchedule sch2 = stamped(new AppointmentSchedule());
        sch2.setAppointmentService(line2);
        sch2.setServiceStage(stageWash);
        sch2.setStartsAt(at(start2));
        sch2.setEndsAt(at(start2).plusMinutes(30));
        sch2.setStatus("PENDING");
        persist(sch2);

        AppointmentDetail det2 = stamped(new AppointmentDetail());
        det2.setAppointmentSchedule(sch2);
        det2.setBarber(barber);
        det2.setTaskDescription("Gội");
        det2.setStartsAt(sch2.getStartsAt());
        det2.setEndsAt(sch2.getEndsAt());
        det2.setStatus("PENDING");
        persist(det2);

        em.flush();
        if (reserveLocks) {
            scheduleService.reserveBooking(det1.getId());
            scheduleService.reserveBooking(det2.getId());
        }
        return new BookingFixture(appt, line1, line2, sch1, sch2);
    }

    @Test
    void activeBookingRetainsItsDepositUntilCancelled() {
        BookingFixture fx = createTwoLineBooking(customerWithEmail, "09:00", "09:30", true);
        scheduleService.createBookingHold(fx.appointment().getId(), new BigDecimal("50000"));

        var collection = new PaymentCollectionForm();
        collection.setAppointmentId(fx.appointment().getId());
        collection.setAmount(new BigDecimal("50000"));
        collection.setMethod("CASH");
        collection.setIdempotencyKey("deposit-original");
        var first = paymentService.recordCollection(collection);
        assertEquals("CONFIRMED", first.appointmentStatus());

        var refund = new PaymentRefundForm();
        refund.setAmount(new BigDecimal("30000"));
        refund.setMethod("CASH");
        refund.setIdempotencyKey("deposit-refund");
        var blocked = assertThrows(Tv5ValidationException.class,
                () -> paymentService.recordRefund(first.payment().getId(), refund));
        assertTrue(blocked.getMessage().contains("sau khi hủy lịch"));
        assertEquals(0, paymentService.getAppointmentSummary(fx.appointment().getId()).refundedTotal().signum());

        bookingService.cancelAppointment(CancelRequestDto.builder().appointmentId(fx.appointment().getId())
                .reason("Khách yêu cầu hủy").build(), null, true);
        assertEquals("CANCELLED", paymentService.recordRefund(first.payment().getId(), refund).appointmentStatus());
    }

    @Test
    void collectionGreedyAllocationAndF19HoldAutoConfirm() {
        BookingFixture fx = createTwoLineBooking(customerWithEmail, "09:00", "09:30", true);
        scheduleService.createBookingHold(fx.appointment().getId(), new BigDecimal("50000"));

        PaymentCollectionForm partial = new PaymentCollectionForm();
        partial.setAppointmentId(fx.appointment().getId());
        partial.setAmount(new BigDecimal("30000"));
        partial.setMethod("CASH");
        partial.setIdempotencyKey("col-partial-1");

        PaymentViews.RecordedResult firstResult = paymentService.recordCollection(partial);
        assertFalse(firstResult.idempotentReplay());
        assertFalse(firstResult.holdConfirmedNow());
        assertEquals("WAITING", firstResult.holdStatus());
        assertEquals("PENDING", firstResult.appointmentStatus());
        assertEquals(1, firstResult.allocations().size());
        assertEquals(fx.line1().getId(), firstResult.allocations().getFirst().getAppointmentServiceId());
        assertEquals(0, new BigDecimal("30000").compareTo(firstResult.allocations().getFirst().getAmount()));

        MutableClockConfig.NOW.set(BASE_INSTANT.plusSeconds(120));

        PaymentCollectionForm overDeposit = new PaymentCollectionForm();
        overDeposit.setAppointmentId(fx.appointment().getId());
        overDeposit.setAmount(new BigDecimal("120000"));
        overDeposit.setMethod("BANK_TRANSFER");
        overDeposit.setIdempotencyKey("col-over-deposit");
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordCollection(overDeposit));

        PaymentCollectionForm completeDeposit = new PaymentCollectionForm();
        completeDeposit.setAppointmentId(fx.appointment().getId());
        completeDeposit.setAmount(new BigDecimal("20000"));
        completeDeposit.setMethod("BANK_TRANSFER");
        completeDeposit.setTransactionReference("VCB-999");
        completeDeposit.setIdempotencyKey("col-deposit-2");

        PaymentViews.RecordedResult secondResult = paymentService.recordCollection(completeDeposit);
        assertFalse(secondResult.idempotentReplay());
        assertTrue(secondResult.holdConfirmedNow());
        assertEquals("PAID", secondResult.holdStatus());
        assertEquals("CONFIRMED", secondResult.appointmentStatus());
        assertEquals(1, secondResult.allocations().size());
        assertEquals(0, new BigDecimal("20000").compareTo(secondResult.allocations().getFirst().getAmount()));

        PaymentCollectionForm rest = new PaymentCollectionForm();
        rest.setAppointmentId(fx.appointment().getId());
        rest.setAmount(new BigDecimal("100000"));
        rest.setMethod("CASH");
        rest.setIdempotencyKey("col-rest-before-done");
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordCollection(rest));

        fx.appointment().setStatus("IN_PROGRESS");
        persist(fx.appointment());
        em.flush();
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordCollection(rest));

        completeFixture(fx);
        PaymentViews.RecordedResult finalResult = paymentService.recordCollection(rest);
        assertEquals(2, finalResult.allocations().size());
        assertEquals(0, new BigDecimal("50000").compareTo(finalResult.allocations().get(0).getAmount()));
        assertEquals(0, new BigDecimal("50000").compareTo(finalResult.allocations().get(1).getAmount()));

        BookingHold refreshedHold = bookingHoldRepository.findByAppointmentId(fx.appointment().getId()).orElseThrow();
        assertEquals("PAID", refreshedHold.getStatus());
        assertEquals(OffsetDateTime.now(clock), refreshedHold.getResolvedAt());

        PaymentViews.AppointmentSummary summary = paymentService.getAppointmentSummary(fx.appointment().getId());
        assertEquals(0, new BigDecimal("150000").compareTo(summary.agreedTotal()));
        assertEquals(0, new BigDecimal("150000").compareTo(summary.netPaid()));
        assertEquals(0, BigDecimal.ZERO.compareTo(summary.remaining()));
    }

    @Test
    void rejectsBr09MismatchOverpaymentCancelledAndExpiredHold() {
        BookingFixture fx = createTwoLineBooking(customerWithEmail, "10:00", "10:30", true);
        completeFixture(fx);

        PaymentCollectionForm br09Mismatch = new PaymentCollectionForm();
        br09Mismatch.setAppointmentId(fx.appointment().getId());
        br09Mismatch.setAmount(new BigDecimal("100000"));
        br09Mismatch.setMethod("CASH");
        br09Mismatch.setIdempotencyKey("mismatch-1");
        br09Mismatch.setAllocations(List.of(
                new PaymentAllocationLineForm(fx.line1().getId(), new BigDecimal("50000")),
                new PaymentAllocationLineForm(fx.line2().getId(), new BigDecimal("40000"))
        ));
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordCollection(br09Mismatch));

        PaymentCollectionForm overpayment = new PaymentCollectionForm();
        overpayment.setAppointmentId(fx.appointment().getId());
        overpayment.setAmount(new BigDecimal("60000"));
        overpayment.setMethod("CARD");
        overpayment.setIdempotencyKey("overpay-1");
        overpayment.setAllocations(List.of(
                new PaymentAllocationLineForm(fx.line2().getId(), new BigDecimal("60000"))
        ));
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordCollection(overpayment));

        PaymentCollectionForm duplicateLine = new PaymentCollectionForm();
        duplicateLine.setAppointmentId(fx.appointment().getId());
        duplicateLine.setAmount(new BigDecimal("60000"));
        duplicateLine.setMethod("CASH");
        duplicateLine.setIdempotencyKey("dup-line-1");
        duplicateLine.setAllocations(List.of(
                new PaymentAllocationLineForm(fx.line1().getId(), new BigDecimal("30000")),
                new PaymentAllocationLineForm(fx.line1().getId(), new BigDecimal("30000"))
        ));
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordCollection(duplicateLine));

        Appointment cancelledAppt = createTwoLineBooking(customerWithEmail, "12:00", "12:30", false).appointment();
        cancelledAppt.setStatus("CANCELLED");
        persist(cancelledAppt);
        em.flush();

        PaymentCollectionForm onCancelled = new PaymentCollectionForm();
        onCancelled.setAppointmentId(cancelledAppt.getId());
        onCancelled.setAmount(new BigDecimal("50000"));
        onCancelled.setMethod("CASH");
        onCancelled.setIdempotencyKey("cancelled-appt-1");
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordCollection(onCancelled));

        fx.line2().setStatus("CANCELLED");
        persist(fx.line2());
        em.flush();

        PaymentCollectionForm onCancelledLine = new PaymentCollectionForm();
        onCancelledLine.setAppointmentId(fx.appointment().getId());
        onCancelledLine.setAmount(new BigDecimal("10000"));
        onCancelledLine.setMethod("CASH");
        onCancelledLine.setIdempotencyKey("cancelled-line-1");
        onCancelledLine.setAllocations(List.of(
                new PaymentAllocationLineForm(fx.line2().getId(), new BigDecimal("10000"))
        ));
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordCollection(onCancelledLine));

        BookingFixture expiredFx = createTwoLineBooking(customerPhoneOnly, "11:00", "11:30", true);
        scheduleService.createBookingHold(expiredFx.appointment().getId(), new BigDecimal("50000"));
        MutableClockConfig.NOW.set(BASE_INSTANT.plusSeconds(16 * 60L));
        scheduleService.expireBookingHolds(branch.getId());

        PaymentCollectionForm onExpired = new PaymentCollectionForm();
        onExpired.setAppointmentId(expiredFx.appointment().getId());
        onExpired.setAmount(new BigDecimal("50000"));
        onExpired.setMethod("CASH");
        onExpired.setIdempotencyKey("expired-1");
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordCollection(onExpired));
    }

    @Test
    void idempotentReplayAndKeyConflictDetectionForCollectionAndRefund() {
        BookingFixture fx = createTwoLineBooking(customerWithEmail, "13:00", "13:30", false);
        completeFixture(fx);

        PaymentCollectionForm form = new PaymentCollectionForm();
        form.setAppointmentId(fx.appointment().getId());
        form.setAmount(new BigDecimal("100000"));
        form.setMethod("EWALLET");
        form.setIdempotencyKey("idem-col-key");

        PaymentViews.RecordedResult first = paymentService.recordCollection(form);
        assertFalse(first.idempotentReplay());

        PaymentViews.RecordedResult replayOmitted = paymentService.recordCollection(form);
        assertTrue(replayOmitted.idempotentReplay());
        assertEquals(first.payment().getId(), replayOmitted.payment().getId());

        PaymentCollectionForm replayExplicit = new PaymentCollectionForm();
        replayExplicit.setAppointmentId(fx.appointment().getId());
        replayExplicit.setAmount(new BigDecimal("100000"));
        replayExplicit.setMethod("EWALLET");
        replayExplicit.setIdempotencyKey("idem-col-key");
        replayExplicit.setAllocations(List.of(
                new PaymentAllocationLineForm(fx.line1().getId(), new BigDecimal("100000"))
        ));
        PaymentViews.RecordedResult explicitMatch = paymentService.recordCollection(replayExplicit);
        assertTrue(explicitMatch.idempotentReplay());
        assertEquals(first.payment().getId(), explicitMatch.payment().getId());

        PaymentCollectionForm conflictAmount = new PaymentCollectionForm();
        conflictAmount.setAppointmentId(fx.appointment().getId());
        conflictAmount.setAmount(new BigDecimal("90000"));
        conflictAmount.setMethod("EWALLET");
        conflictAmount.setIdempotencyKey("idem-col-key");
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordCollection(conflictAmount));

        PaymentCollectionForm conflictMethod = new PaymentCollectionForm();
        conflictMethod.setAppointmentId(fx.appointment().getId());
        conflictMethod.setAmount(new BigDecimal("100000"));
        conflictMethod.setMethod("CASH");
        conflictMethod.setIdempotencyKey("idem-col-key");
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordCollection(conflictMethod));

        PaymentCollectionForm conflictAlloc = new PaymentCollectionForm();
        conflictAlloc.setAppointmentId(fx.appointment().getId());
        conflictAlloc.setAmount(new BigDecimal("100000"));
        conflictAlloc.setMethod("EWALLET");
        conflictAlloc.setIdempotencyKey("idem-col-key");
        conflictAlloc.setAllocations(List.of(
                new PaymentAllocationLineForm(fx.line1().getId(), new BigDecimal("50000")),
                new PaymentAllocationLineForm(fx.line2().getId(), new BigDecimal("50000"))
        ));
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordCollection(conflictAlloc));

        PaymentRefundForm refundForm = new PaymentRefundForm();
        refundForm.setAmount(new BigDecimal("40000"));
        refundForm.setMethod("EWALLET");
        refundForm.setIdempotencyKey("idem-ref-key");

        PaymentViews.RecordedResult firstRefund = paymentService.recordRefund(first.payment().getId(), refundForm);
        assertFalse(firstRefund.idempotentReplay());
        PaymentViews.RecordedResult replayRefund = paymentService.recordRefund(first.payment().getId(), refundForm);
        assertTrue(replayRefund.idempotentReplay());
        assertEquals(firstRefund.payment().getId(), replayRefund.payment().getId());

        PaymentRefundForm conflictRefund = new PaymentRefundForm();
        conflictRefund.setAmount(new BigDecimal("30000"));
        conflictRefund.setMethod("EWALLET");
        conflictRefund.setIdempotencyKey("idem-ref-key");
        assertThrows(Tv5ValidationException.class,
                () -> paymentService.recordRefund(first.payment().getId(), conflictRefund));

        assertEquals(2, paymentRepository.findByAppointmentIdOrderByCreatedAtDescIdDesc(fx.appointment().getId()).size());
    }

    @Test
    void refundRespectsPaymentAndLineCaps() {
        BookingFixture fx = createTwoLineBooking(customerWithEmail, "14:00", "14:30", false);
        completeFixture(fx);

        PaymentCollectionForm col1 = new PaymentCollectionForm();
        col1.setAppointmentId(fx.appointment().getId());
        col1.setAmount(new BigDecimal("100000"));
        col1.setMethod("CASH");
        col1.setIdempotencyKey("cap-col-1");
        col1.setAllocations(List.of(
                new PaymentAllocationLineForm(fx.line1().getId(), new BigDecimal("60000")),
                new PaymentAllocationLineForm(fx.line2().getId(), new BigDecimal("40000"))
        ));
        Long pay1Id = paymentService.recordCollection(col1).payment().getId();

        PaymentCollectionForm col2 = new PaymentCollectionForm();
        col2.setAppointmentId(fx.appointment().getId());
        col2.setAmount(new BigDecimal("10000"));
        col2.setMethod("CASH");
        col2.setIdempotencyKey("cap-col-2");
        col2.setAllocations(List.of(
                new PaymentAllocationLineForm(fx.line2().getId(), new BigDecimal("10000"))
        ));
        paymentService.recordCollection(col2);

        PaymentRefundForm overOriginalTotal = new PaymentRefundForm();
        overOriginalTotal.setAmount(new BigDecimal("110000"));
        overOriginalTotal.setMethod("CASH");
        overOriginalTotal.setIdempotencyKey("cap-ref-over-total");
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordRefund(pay1Id, overOriginalTotal));

        PaymentRefundForm overOriginalLine = new PaymentRefundForm();
        overOriginalLine.setAmount(new BigDecimal("50000"));
        overOriginalLine.setMethod("CASH");
        overOriginalLine.setIdempotencyKey("cap-ref-over-line");
        overOriginalLine.setAllocations(List.of(
                new PaymentAllocationLineForm(fx.line2().getId(), new BigDecimal("50000"))
        ));
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordRefund(pay1Id, overOriginalLine));

        PaymentRefundForm ref1 = new PaymentRefundForm();
        ref1.setAmount(new BigDecimal("60000"));
        ref1.setMethod("CASH");
        ref1.setIdempotencyKey("cap-ref-1");
        ref1.setAllocations(List.of(
                new PaymentAllocationLineForm(fx.line1().getId(), new BigDecimal("40000")),
                new PaymentAllocationLineForm(fx.line2().getId(), new BigDecimal("20000"))
        ));
        paymentService.recordRefund(pay1Id, ref1);

        PaymentRefundForm overRemainingOrig = new PaymentRefundForm();
        overRemainingOrig.setAmount(new BigDecimal("50000"));
        overRemainingOrig.setMethod("CASH");
        overRemainingOrig.setIdempotencyKey("cap-ref-over-rem");
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordRefund(pay1Id, overRemainingOrig));

        PaymentRefundForm ref2 = new PaymentRefundForm();
        ref2.setAmount(new BigDecimal("40000"));
        ref2.setMethod("CASH");
        ref2.setIdempotencyKey("cap-ref-2");
        paymentService.recordRefund(pay1Id, ref2);

        PaymentViews.AppointmentSummary summary = paymentService.getAppointmentSummary(fx.appointment().getId());
        assertEquals(0, new BigDecimal("10000").compareTo(summary.netPaid()));
        assertEquals(0, new BigDecimal("140000").compareTo(summary.remaining()));
    }

    @Test
    void notificationEnqueueIdempotencyDispatchAndCancelledScheduleAutoCancel() {
        BookingFixture fx = createTwoLineBooking(customerWithEmail, "15:00", "15:30", false);
        BookingFixture phoneFx = createTwoLineBooking(customerPhoneOnly, "16:00", "16:30", false);

        OffsetDateTime now = OffsetDateTime.now(clock);
        NotificationDto first = notificationService.enqueue(
                fx.schedule1().getId(), "BOOKED", now, "ntf-idem-1");
        assertEquals("EMAIL", first.getChannel());
        assertEquals("khach.a@example.com", first.getDestination());
        assertEquals("PENDING", first.getStatus());

        JsonNode payloadJson = objectMapper.readTree(first.getPayload());
        assertEquals(fx.appointment().getAppointmentCode(), payloadJson.get("appointmentCode").asString());
        assertEquals("BOOKED", payloadJson.get("type").asString());

        NotificationDto duplicate = notificationService.enqueue(
                fx.schedule1().getId(), "BOOKED", now.plusMinutes(5), "ntf-idem-1");
        assertEquals(first.getId(), duplicate.getId());

        NotificationDto smsNtf = notificationService.enqueue(
                phoneFx.schedule1().getId(), "REMINDER", now, "ntf-sms-1");
        assertEquals("SMS", smsNtf.getChannel());
        assertEquals(customerPhoneOnly.getAccount().getPhone(), smsNtf.getDestination());

        fx.schedule2().setStatus("CANCELLED");
        persist(fx.schedule2());
        em.flush();

        NotificationDto staleReminder = notificationService.enqueue(
                fx.schedule2().getId(), "REMINDER", now, "ntf-stale-1");
        NotificationDto cancelNotice = notificationService.enqueue(
                fx.schedule2().getId(), "CANCELLED", now, "ntf-cancel-notice-1");

        NotificationViews.DispatchSummary summary = notificationService.processDueNotifications();
        assertEquals(4, summary.processedCount());
        assertEquals(3, summary.sentCount());
        assertEquals(1, summary.cancelledCount());
        assertEquals(0, summary.failedCount());

        Notification sentFirst = notificationRepository.findById(first.getId()).orElseThrow();
        assertEquals("SENT", sentFirst.getStatus());
        assertEquals("LOCAL-" + first.getId() + "-1", sentFirst.getProviderReference());
        assertNotNull(sentFirst.getSentAt());

        Notification cancelledStale = notificationRepository.findById(staleReminder.getId()).orElseThrow();
        assertEquals("CANCELLED", cancelledStale.getStatus());

        Notification sentCancelNotice = notificationRepository.findById(cancelNotice.getId()).orElseThrow();
        assertEquals("SENT", sentCancelNotice.getStatus());
    }

    @Test
    void notificationFailureBackoffMaxAttemptsAndRetryCancel() {
        BookingFixture fx = createTwoLineBooking(customerWithEmail, "16:30", "17:00", false);
        OffsetDateTime t0 = OffsetDateTime.now(clock);

        Notification broken = new Notification();
        broken.setAppointmentSchedule(fx.schedule1());
        broken.setChannel("EMAIL");
        broken.setType("REMINDER");
        broken.setDestination("");
        broken.setPayload("{\"type\":\"REMINDER\"}");
        broken.setScheduledAt(t0);
        broken.setStatus("PENDING");
        broken.setAttemptCount(0);
        broken.setIdempotencyKey("broken-ntf-1");
        broken.setCreatedAt(t0);
        broken.setUpdatedAt(t0);
        notificationRepository.saveAndFlush(broken);

        NotificationViews.DispatchSummary run1 = notificationService.processDueNotifications();
        assertEquals(1, run1.requeuedCount());
        em.flush();
        em.refresh(broken);
        assertEquals("PENDING", broken.getStatus());
        assertEquals(1, broken.getAttemptCount());
        assertNotNull(broken.getLastError());
        assertEquals(t0.plusMinutes(5), broken.getScheduledAt());

        MutableClockConfig.NOW.set(BASE_INSTANT.plusSeconds(4 * 60L));
        NotificationViews.DispatchSummary tooEarly = notificationService.processDueNotifications();
        assertEquals(0, tooEarly.processedCount());

        MutableClockConfig.NOW.set(BASE_INSTANT.plusSeconds(5 * 60L));
        NotificationViews.DispatchSummary run2 = notificationService.processDueNotifications();
        assertEquals(1, run2.requeuedCount());

        MutableClockConfig.NOW.set(BASE_INSTANT.plusSeconds(10 * 60L));
        NotificationViews.DispatchSummary run3 = notificationService.processDueNotifications();
        assertEquals(1, run3.failedCount());
        em.flush();
        em.refresh(broken);
        assertEquals("FAILED", broken.getStatus());
        assertEquals(3, broken.getAttemptCount());

        assertThrows(Tv5ValidationException.class, () -> notificationService.cancel(broken.getId()));

        broken.setDestination("recovered@example.com");
        notificationRepository.saveAndFlush(broken);
        NotificationDto retried = notificationService.retry(broken.getId());
        assertEquals("PENDING", retried.getStatus());
        assertEquals(0, retried.getAttemptCount());
        assertNull(retried.getLastError());

        NotificationViews.DispatchSummary afterRetry = notificationService.processDueNotifications();
        assertEquals(1, afterRetry.sentCount());

        NotificationDto pendingToCancel = notificationService.enqueue(
                fx.schedule2().getId(), "REMINDER", OffsetDateTime.now(clock), "cancel-me-1");
        NotificationDto cancelled = notificationService.cancel(pendingToCancel.getId());
        assertEquals("CANCELLED", cancelled.getStatus());
        assertThrows(Tv5ValidationException.class, () -> notificationService.retry(cancelled.getId()));
    }

    @Test
    void paidInvoiceHidesCollectionUntilRefundCreatesAnOutstandingBalance() throws Exception {
        var fx = createTwoLineBooking(customerWithEmail, "08:00", "08:30", true);
        completeFixture(fx);
        String invoice = "/admin/payments?appointmentId=" + fx.appointment().getId();
        var collection = new PaymentCollectionForm();
        collection.setAppointmentId(fx.appointment().getId());
        collection.setAmount(new BigDecimal("150000"));
        collection.setMethod("CASH");
        collection.setIdempotencyKey("paid-invoice-ui-collection");
        var payment = paymentService.recordCollection(collection);

        mvc.perform(get(invoice))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đã thu đủ")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("id=\"collectionForm\""))));

        var refund = new PaymentRefundForm();
        refund.setAmount(new BigDecimal("40000"));
        refund.setMethod("CASH");
        refund.setIdempotencyKey("paid-invoice-ui-refund");
        paymentService.recordRefund(payment.payment().getId(), refund);

        mvc.perform(get(invoice))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Giá đã chốt giữ nguyên sau khi hoàn tiền.")))
                .andExpect(content().string(containsString("id=\"collectionForm\"")))
                .andExpect(content().string(containsString("40.000 VNĐ")));
        var summary = paymentService.getAppointmentSummary(fx.appointment().getId());
        assertEquals(0, new BigDecimal("150000").compareTo(summary.agreedTotal()));
        assertEquals(0, new BigDecimal("40000").compareTo(summary.remaining()));
    }

    @Test
    void mockMvcEndpointsForPaymentsAndNotifications() throws Exception {
        BookingFixture fx = createTwoLineBooking(customerWithEmail, "08:00", "08:30", true);
        scheduleService.createBookingHold(fx.appointment().getId(), new BigDecimal("50000"));

        mvc.perform(get("/admin/payments").param("appointmentId", fx.appointment().getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(fx.appointment().getAppointmentCode())))
                .andExpect(content().string(containsString("150.000 VNĐ")))
                .andExpect(content().string(containsString("Chờ cọc")));

        mvc.perform(get("/api/admin/payments/appointments/" + fx.appointment().getId() + "/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appointmentCode").value(fx.appointment().getAppointmentCode()))
                .andExpect(jsonPath("$.agreedTotal").value(150000));

        mvc.perform(get("/api/admin/payments/appointments/9999999/summary"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").exists());

        mvc.perform(post("/admin/payments").with(csrf())
                        .param("appointmentId", fx.appointment().getId().toString())
                        .param("amount", "-50")
                        .param("method", "CASH")
                        .param("idempotencyKey", "mvc-bad-amt"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/payments?appointmentId=" + fx.appointment().getId()))
                .andExpect(flash().attributeExists("failure"));

        mvc.perform(post("/admin/payments").with(csrf())
                        .param("appointmentId", fx.appointment().getId().toString())
                        .param("amount", "100000")
                        .param("method", "CASH")
                        .param("idempotencyKey", "mvc-over-deposit"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/payments?appointmentId=" + fx.appointment().getId()))
                .andExpect(flash().attributeExists("failure"));

        mvc.perform(post("/admin/payments").with(csrf())
                        .param("appointmentId", fx.appointment().getId().toString())
                        .param("amount", "50000")
                        .param("method", "CASH")
                        .param("idempotencyKey", "mvc-col-1")
                        .param("returnUrl", "https://evil.example/phish"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/payments?appointmentId=" + fx.appointment().getId()))
                .andExpect(flash().attribute("notice", containsString("F19")));

        Long paymentId = paymentRepository.findByIdempotencyKey("mvc-col-1").orElseThrow().getId();
        completeFixture(fx);

        mvc.perform(post("/admin/payments/" + paymentId + "/refund").with(csrf())
                        .param("appointmentId", fx.appointment().getId().toString())
                        .param("amount", "40000")
                        .param("method", "CASH")
                        .param("idempotencyKey", "mvc-ref-1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/payments?appointmentId=" + fx.appointment().getId()))
                .andExpect(flash().attributeExists("notice"));

        mvc.perform(get("/admin/payments").param("appointmentId", fx.appointment().getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đã hoàn: 40.000 VNĐ")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("-40.000"))));

        mvc.perform(get("/admin/payments").param("appointmentId", "999999"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("failure"));

        mvc.perform(post("/admin/payments").with(csrf())
                        .param("appointmentId", fx.appointment().getId().toString())
                        .param("amount", "50000")
                        .param("method", "CARD")
                        .param("idempotencyKey", "mvc-col-2")
                        .param("allocations[0].appointmentServiceId", fx.line1().getId().toString())
                        .param("allocations[0].amount", "")
                        .param("allocations[1].appointmentServiceId", fx.line2().getId().toString())
                        .param("allocations[1].amount", "50000")
                        .param("returnUrl", "/admin/appointments"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/appointments"))
                .andExpect(flash().attributeExists("notice"));

        mvc.perform(get("/admin/payments")
                        .param("appointmentId", fx.appointment().getId().toString())
                        .param("type", "COLLECTION")
                        .param("status", "SUCCEEDED")
                        .param("method", "CARD")
                        .param("keyword", fx.appointment().getAppointmentCode()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(fx.appointment().getAppointmentCode())))
                .andExpect(content().string(containsString("CARD")));

        NotificationDto ntf = notificationService.enqueue(
                fx.schedule1().getId(), "BOOKED", OffsetDateTime.now(clock), "mvc-ntf-1");

        mvc.perform(get("/admin/notifications")
                        .param("status", "PENDING")
                        .param("channel", "EMAIL")
                        .param("type", "BOOKED")
                        .param("keyword", fx.appointment().getAppointmentCode()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(fx.appointment().getAppointmentCode())))
                .andExpect(content().string(containsString("Chạy gửi ngay")));

        mvc.perform(post("/admin/notifications/" + ntf.getId() + "/cancel").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/notifications"))
                .andExpect(flash().attributeExists("notice"));

        mvc.perform(post("/admin/notifications/" + ntf.getId() + "/retry").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/notifications"))
                .andExpect(flash().attributeExists("failure"));

        notificationService.enqueue(fx.schedule2().getId(), "BOOKED", OffsetDateTime.now(clock), "mvc-ntf-2");
        mvc.perform(post("/admin/notifications/dispatch").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/notifications"))
                .andExpect(flash().attribute("notice", containsString("gửi 1")));
    }
    @Test
    void adminNotificationsPaginatesFilteredResultsAndKeepsListContext() throws Exception {
        var fixture = createTwoLineBooking(customerWithEmail, "08:00", "08:30", false);
        var due = OffsetDateTime.now(clock);
        long oldest = notificationService.enqueue(fixture.schedule1().getId(), "BOOKED", due, "page_%_0").getId();
        for (int i = 1; i <= 20; i++) {
            notificationService.enqueue(fixture.schedule1().getId(), "BOOKED", due, "page_%_" + i);
        }
        notificationService.enqueue(fixture.schedule1().getId(), "BOOKED", due, "page-abcd");

        String url = "/admin/notifications";
        mvc.perform(get(url).param("status", "pending").param("keyword", "PAGE_%_"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Trang 1 / 2 · 21 thông báo")))
                .andExpect(content().string(containsString("page=1&amp;status=PENDING")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString(">#" + oldest + "<"))));
        mvc.perform(get(url).param("page", "100").param("status", "PENDING").param("keyword", "PAGE_%_"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Trang 2 / 2 · 21 thông báo")))
                .andExpect(content().string(containsString(">#" + oldest + "<")));
        mvc.perform(post(url + "/" + oldest + "/cancel").with(csrf())
                        .param("page", "1").param("status", "PENDING"))
                .andExpect(redirectedUrl(url + "?page=1&status=PENDING"));
    }

    @Test
    void adminPaymentsRendersOrderDetailLinksAndDetailPageReturnsOk() throws Exception {
        var fx = createTwoLineBooking(customerWithEmail, "08:00", "08:30", true);
        completeFixture(fx);
        long appointmentId = fx.appointment().getId();
        String detailHref = "/admin/appointments/" + appointmentId;

        var collection = new PaymentCollectionForm();
        collection.setAppointmentId(appointmentId);
        collection.setAmount(new BigDecimal("100000"));
        collection.setMethod("CASH");
        collection.setIdempotencyKey("detail-links-collection");
        var recorded = paymentService.recordCollection(collection);

        var refund = new PaymentRefundForm();
        refund.setAmount(new BigDecimal("30000"));
        refund.setMethod("CASH");
        refund.setIdempotencyKey("detail-links-refund");
        paymentService.recordRefund(recorded.payment().getId(), refund);

        String listHtml = mvc.perform(get("/admin/payments"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/admin/payments?appointmentId=" + appointmentId + "\"")))
                .andExpect(content().string(containsString("href=\"" + detailHref + "\"")))
                .andExpect(content().string(containsString("Chi tiết đơn")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Xem chi tiết đơn"))))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertEquals(2, StringUtils.countOccurrencesOf(listHtml, "href=\"" + detailHref + "\""));
        assertEquals(2, StringUtils.countOccurrencesOf(listHtml, ">Chi tiết đơn</a>"));

        String selectedHtml = mvc.perform(get("/admin/payments").param("appointmentId", Long.toString(appointmentId)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"" + detailHref + "\"")))
                .andExpect(content().string(containsString("Xem chi tiết đơn")))
                .andExpect(content().string(containsString("Chi tiết đơn")))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertEquals(3, StringUtils.countOccurrencesOf(selectedHtml, "href=\"" + detailHref + "\""));
        assertEquals(1, StringUtils.countOccurrencesOf(selectedHtml, ">Xem chi tiết đơn</a>"));
        assertEquals(2, StringUtils.countOccurrencesOf(selectedHtml, ">Chi tiết đơn</a>"));

        mvc.perform(get(detailHref))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(fx.appointment().getAppointmentCode())));
    }

    @Test
    void blocksNonDepositCollectionForAllNonCompletedStatusesAndAllowsCancelledCompletedLinesOnly() {
        for (String status : List.of("PENDING", "CONFIRMED", "CHECKED_IN", "IN_PROGRESS", "NO_SHOW", "REJECTED")) {
            BookingFixture fx = createTwoLineBooking(customerWithEmail, "15:00", "15:30", false);
            fx.appointment().setStatus(status);
            persist(fx.appointment());
            em.flush();

            var summary = paymentService.getAppointmentSummary(fx.appointment().getId());
            assertFalse(summary.canCollect(), "Status " + status + " must block collection without deposit hold");
            assertEquals(0, BigDecimal.ZERO.compareTo(summary.collectibleAmount()));

            PaymentCollectionForm blocked = new PaymentCollectionForm();
            blocked.setAppointmentId(fx.appointment().getId());
            blocked.setAmount(new BigDecimal("50000"));
            blocked.setMethod("CASH");
            blocked.setIdempotencyKey("blocked-status-" + status);
            assertThrows(Tv5ValidationException.class, () -> paymentService.recordCollection(blocked));
        }

        BookingFixture noShowWithHold = createTwoLineBooking(customerWithEmail, "16:00", "16:30", true);
        scheduleService.createBookingHold(noShowWithHold.appointment().getId(), new BigDecimal("50000"));
        noShowWithHold.appointment().setStatus("NO_SHOW");
        persist(noShowWithHold.appointment());
        em.flush();
        assertFalse(paymentService.getAppointmentSummary(noShowWithHold.appointment().getId()).canCollect());
        PaymentCollectionForm noShowForm = new PaymentCollectionForm();
        noShowForm.setAppointmentId(noShowWithHold.appointment().getId());
        noShowForm.setAmount(new BigDecimal("50000"));
        noShowForm.setMethod("CASH");
        noShowForm.setIdempotencyKey("noshow-with-hold");
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordCollection(noShowForm));

        BookingFixture partialCancelled = createTwoLineBooking(customerWithEmail, "17:00", "17:30", false);
        partialCancelled.line1().setStatus("COMPLETED");
        partialCancelled.line2().setStatus("PENDING");
        partialCancelled.appointment().setStatus("CANCELLED");
        persist(partialCancelled.line1());
        persist(partialCancelled.line2());
        persist(partialCancelled.appointment());
        em.flush();

        var cancelSummary = paymentService.getAppointmentSummary(partialCancelled.appointment().getId());
        assertTrue(cancelSummary.canCollect());
        assertFalse(cancelSummary.depositOnlyCollection());
        assertEquals(0, new BigDecimal("100000").compareTo(cancelSummary.collectibleAmount()));

        PaymentCollectionForm payUncompletedLine = new PaymentCollectionForm();
        payUncompletedLine.setAppointmentId(partialCancelled.appointment().getId());
        payUncompletedLine.setAmount(new BigDecimal("50000"));
        payUncompletedLine.setMethod("CASH");
        payUncompletedLine.setIdempotencyKey("cancel-uncompleted-line");
        payUncompletedLine.setAllocations(List.of(
                new PaymentAllocationLineForm(partialCancelled.line2().getId(), new BigDecimal("50000"))
        ));
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordCollection(payUncompletedLine));

        PaymentCollectionForm exceedCompletedLine = new PaymentCollectionForm();
        exceedCompletedLine.setAppointmentId(partialCancelled.appointment().getId());
        exceedCompletedLine.setAmount(new BigDecimal("120000"));
        exceedCompletedLine.setMethod("CASH");
        exceedCompletedLine.setIdempotencyKey("cancel-exceed-completed");
        assertThrows(Tv5ValidationException.class, () -> paymentService.recordCollection(exceedCompletedLine));

        PaymentCollectionForm payCompletedLine = new PaymentCollectionForm();
        payCompletedLine.setAppointmentId(partialCancelled.appointment().getId());
        payCompletedLine.setAmount(new BigDecimal("100000"));
        payCompletedLine.setMethod("CASH");
        payCompletedLine.setIdempotencyKey("cancel-completed-ok");
        var paid = paymentService.recordCollection(payCompletedLine);
        assertEquals(1, paid.allocations().size());
        assertEquals(partialCancelled.line1().getId(), paid.allocations().getFirst().getAppointmentServiceId());
    }

    @Test
    void adminPaymentsHtmlHidesCollectionFormWhenBlockedAndCapsDepositOnlyForm() throws Exception {
        BookingFixture inProgress = createTwoLineBooking(customerWithEmail, "18:00", "18:30", false);
        inProgress.appointment().setStatus("IN_PROGRESS");
        persist(inProgress.appointment());
        em.flush();

        mvc.perform(get("/admin/payments").param("appointmentId", inProgress.appointment().getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Chưa thể thu tiền khi lịch hẹn chưa hoàn thành (COMPLETED).")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("id=\"collectionForm\""))));

        BookingFixture pendingHold = createTwoLineBooking(customerWithEmail, "08:00", "08:30", true);
        scheduleService.createBookingHold(pendingHold.appointment().getId(), new BigDecimal("50000"));

        mvc.perform(get("/admin/payments").param("appointmentId", pendingHold.appointment().getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"collectionForm\"")))
                .andExpect(content().string(containsString("chỉ được thu phần tiền cọc giữ chỗ còn lại tối đa")))
                .andExpect(content().string(containsString("value=\"50000\"")))
                .andExpect(content().string(containsString("max=\"50000.00\"")));
    }

    private void completeFixture(BookingFixture fx) {
        fx.line1().setStatus("COMPLETED");
        fx.line2().setStatus("COMPLETED");
        fx.appointment().setStatus("COMPLETED");
        persist(fx.line1());
        persist(fx.line2());
        persist(fx.appointment());
        em.flush();
    }

    private <T> T persist(T entity) {
        em.persist(entity);
        return entity;
    }
}
