package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.controller.BookingController;
import com.BarbershopAppointmentBooking.mvc.dto.booking.AppointmentViewDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.BookingDraftDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.BookingRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.CancelRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.RescheduleRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.StageBookingRequestDto;
import com.BarbershopAppointmentBooking.mvc.dto.booking.TimeSlotDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.ScheduleRequests;
import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPayRateForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPortalRequests;
import com.BarbershopAppointmentBooking.mvc.dto.request.PaymentCollectionForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.PaymentRefundForm;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.exception.ScheduleException;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceLevelPriceForm;
import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Admin;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BarberLevel;
import com.BarbershopAppointmentBooking.mvc.entity.BarberSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.BarberService;
import com.BarbershopAppointmentBooking.mvc.entity.BarberServiceId;
import com.BarbershopAppointmentBooking.mvc.entity.BookingHold;
import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.entity.BranchSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import com.BarbershopAppointmentBooking.mvc.entity.Notification;
import com.BarbershopAppointmentBooking.mvc.entity.ScheduleTemplate;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceCategory;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceLevelPrice;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.BarbershopAppointmentBooking.mvc.exception.BookingConflictException;
import com.BarbershopAppointmentBooking.mvc.exception.BookingException;
import com.BarbershopAppointmentBooking.mvc.repository.BarberScheduleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BookingHoldRepository;
import com.BarbershopAppointmentBooking.mvc.repository.NotificationRepository;
import com.BarbershopAppointmentBooking.mvc.security.AuthSessionKeys;
import com.BarbershopAppointmentBooking.mvc.security.AccountPrincipal;
import com.BarbershopAppointmentBooking.mvc.security.Roles;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:booking-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
@Import(BookingIntegrationTest.TimeConfig.class)
class BookingIntegrationTest {

    @TestConfiguration
    static class TimeConfig {
        @Bean
        @Primary
        Clock bookingTestClock() {
            // 2026-12-09 08:00 Asia/Ho_Chi_Minh (01:00 UTC)
            return new PayrollTestClock();
        }
    }

    static class PayrollTestClock extends Clock {
        private Instant time = Instant.parse("2026-12-09T01:00:00Z");
        @Override public Instant instant() { return time; }
        @Override public ZoneId getZone() { return ZoneId.of("Asia/Ho_Chi_Minh"); }
        @Override public Clock withZone(ZoneId id) { return Clock.fixed(time,id); }
    }

    @Autowired PayrollPeriodService periods;
    @Autowired MockMvc mvc;
    @Autowired EntityManager em;
    @Autowired BookingService bookingService;
    @Autowired ScheduleService scheduleService;
    @Autowired ServiceManagementService serviceManagement;
    @Autowired CatalogSettingsService catalogSettings;
    @Autowired PaymentService payments;
    @Autowired PayrollService payroll;
    @Autowired CommissionPolicyService commissionPolicy;
    @Autowired BarberPortalService barberPortal;
    @Autowired NotificationRepository notificationRepository;
    @Autowired BookingHoldRepository bookingHoldRepository;
    @Autowired BarberScheduleRepository barberScheduleRepository;
    @Autowired Clock clock;

    private final ZoneId zone = ZoneId.of("Asia/Ho_Chi_Minh");
    private final LocalDate bookingDate = LocalDate.of(2026, 12, 10);

    @Test
    void emptyBranchBookingPageRendersGracefullyWithout500() throws Exception {
        mvc.perform(get("/booking").with(user("customer").roles(Roles.CUSTOMER)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hiện chưa có chi nhánh nào đang hoạt động")))
                .andExpect(content().string(containsString("</html>")));

        mvc.perform(get("/booking/fragments/slots").with(user("customer").roles(Roles.CUSTOMER)).param("date", bookingDate.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("slot-btn"))));
    }

    @Test
    void singleBookingUsesLevelPriceLocksScheduleAndEnqueuesNotification() throws Exception {
        Fixture fx = seedFixture();

        mvc.perform(post("/booking/confirm")
                        .with(csrf())
                        .with(user(fx.customer1.getAccount().getPhone()).roles(Roles.CUSTOMER))
                        .sessionAttr(AuthSessionKeys.LOGGED_IN_CUSTOMER_ID, fx.customer1.getId())
                        .sessionAttr(AuthSessionKeys.CURRENT_USER_ROLE, Roles.CUSTOMER)
                        .param("branchId", fx.branch.getId().toString())
                        .param("serviceIds", fx.singleService.getId().toString())
                        .param("barberId", fx.masterBarber.getId().toString())
                        .param("appointmentDate", bookingDate.toString())
                        .param("startTime", "10:00")
                        .param("contactName", "Khách Booking")
                        .param("contactPhone", "0911112222")
                        .param("policyAccepted", "true")
                        .param("source", "single"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("/booking/success/")));

        List<AppointmentViewDto> list = bookingService.getCustomerAppointments(fx.customer1.getId(), "UPCOMING", null);
        assertEquals(1, list.size());
        AppointmentViewDto created = list.getFirst();
        assertEquals("CONFIRMED", created.getStatus());
        assertEquals(0, new BigDecimal("150000.00").compareTo(created.getTotalPrice()));
        assertEquals(fx.masterBarber.getId(), created.getPrimaryBarberId());

        Long detailId = created.getSchedules().getFirst().getAppointmentDetailId();
        BarberSchedule locked = barberScheduleRepository.findByAppointmentDetailId(detailId).orElseThrow();
        assertEquals("BOOKING", locked.getType());
        assertEquals("ACTIVE", locked.getStatus());

        Long scheduleId = created.getSchedules().getFirst().getScheduleId();
        List<Notification> notifications = notificationRepository.findByAppointmentScheduleIdAndStatus(scheduleId, "PENDING");
        assertEquals(1, notifications.size());
        assertEquals("BOOKED", notifications.getFirst().getType());

        mvc.perform(get("/my-appointments/" + created.getAppointmentId())
                        .with(user(fx.customer1.getAccount().getPhone()).roles(Roles.CUSTOMER))
                        .sessionAttr(AuthSessionKeys.LOGGED_IN_CUSTOMER_ID, fx.customer1.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(created.getAppointmentCode())))
                .andExpect(content().string(containsString("150.000 VNĐ")));
        mvc.perform(get("/my-appointments/" + created.getAppointmentId())
                        .with(user(fx.customer2.getAccount().getPhone()).roles(Roles.CUSTOMER))
                        .sessionAttr(AuthSessionKeys.LOGGED_IN_CUSTOMER_ID, fx.customer2.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void enforces14DayWindowAndCreatesBookingHoldWhenDepositRequested() {
        Fixture fx = seedFixture();

        LocalDate beyond14Days = LocalDate.now(clock.withZone(zone)).plusDays(15);
        assertTrue(bookingService.getAvailableSlots(fx.branch.getId(), List.of(fx.singleService.getId()), fx.masterBarber.getId(), beyond14Days).isEmpty());

        BookingException windowEx = assertThrows(BookingException.class, () -> bookingService.createBooking(BookingRequestDto.builder()
                .branchId(fx.branch.getId())
                .customerId(fx.customer1.getId())
                .serviceIds(List.of(fx.singleService.getId()))
                .barberId(fx.masterBarber.getId())
                .appointmentDate(beyond14Days)
                .startTime(LocalTime.of(10, 0))
                .contactName("Khách Test")
                .contactPhone("0911112222")
                .policyAccepted(true)
                .build()));
        assertEquals("BOOKING_WINDOW_EXCEEDED", windowEx.getCode());

        AppointmentViewDto holdCreated = bookingService.createBooking(BookingRequestDto.builder()
                .branchId(fx.branch.getId())
                .customerId(fx.customer1.getId())
                .serviceIds(List.of(fx.singleService.getId()))
                .barberId(fx.masterBarber.getId())
                .appointmentDate(bookingDate)
                .startTime(LocalTime.of(11, 0))
                .contactName("Khách Cọc")
                .contactPhone("0911112222")
                .depositAmount(new BigDecimal("50000"))
                .policyAccepted(true)
                .build());
        assertEquals("PENDING", holdCreated.getStatus());

        BookingHold hold = bookingHoldRepository.findByAppointmentIdIn(List.of(holdCreated.getAppointmentId())).getFirst();
        assertEquals("WAITING", hold.getStatus());
        assertEquals(0, new BigDecimal("50000.00").compareTo(hold.getRequiredAmount()));
    }

    @Test
    void depositCannotExceedInvoiceAndZeroPriceNeedsNoPayment() {
        Fixture fx = seedFixture();
        var edit = serviceManagement.getEditForm(fx.singleService.getId());
        edit.setBasePrice(new BigDecimal("40000"));
        serviceManagement.update(fx.singleService.getId(), edit);
        var booking = BookingRequestDto.builder().branchId(fx.branch.getId()).customerId(fx.customer1.getId())
                .serviceIds(List.of(fx.singleService.getId())).appointmentDate(bookingDate)
                .barberId(fx.seniorBarber.getId()).depositAmount(new BigDecimal("50000"))
                .contactName("Khách Test").contactPhone("0911112222").policyAccepted(true);
        var capped = bookingService.createBooking(booking.startTime(LocalTime.of(9, 0)).build());
        assertEquals("PENDING", capped.getStatus());
        assertEquals(0, new BigDecimal("40000").compareTo(payments.getAppointmentSummary(capped.getAppointmentId())
                .bookingHold().requiredAmount()));
        // A hold created before this fix can already carry the old fixed amount.
        bookingHoldRepository.findByAppointmentId(capped.getAppointmentId()).orElseThrow()
                .setRequiredAmount(new BigDecimal("50000"));
        em.flush();

        var collection = new PaymentCollectionForm();
        collection.setAppointmentId(capped.getAppointmentId());
        collection.setMethod("CASH");
        collection.setAmount(new BigDecimal("40000"));
        collection.setIdempotencyKey("collect-capped-deposit");
        assertEquals("PAID", payments.recordCollection(collection).holdStatus());
        assertEquals(0, new BigDecimal("40000").compareTo(payments.getAppointmentSummary(capped.getAppointmentId())
                .bookingHold().requiredAmount()));

        edit.setBasePrice(BigDecimal.ZERO);
        serviceManagement.update(fx.singleService.getId(), edit);
        var free = bookingService.createBooking(booking.startTime(LocalTime.of(10, 0)).build());
        assertEquals("CONFIRMED", free.getStatus());
        assertEquals("WAIVED", bookingHoldRepository.findByAppointmentId(free.getAppointmentId()).orElseThrow().getStatus());
    }

    @Test
    void automaticAssignmentPrefersLessBookedBarberWhileExplicitChoiceIsRespected() {
        Fixture fx = seedFixture();
        var first = BookingRequestDto.builder().branchId(fx.branch.getId()).customerId(fx.customer1.getId())
                .serviceIds(List.of(fx.singleService.getId())).appointmentDate(bookingDate)
                .startTime(LocalTime.of(10, 0)).barberId(fx.masterBarber.getId())
                .contactName("Khách Test").contactPhone("0911112222").policyAccepted(true).build();
        assertEquals(fx.masterBarber.getId(), bookingService.createBooking(first).getPrimaryBarberId());

        var automatic = BookingRequestDto.builder().branchId(fx.branch.getId()).customerId(fx.customer2.getId())
                .serviceIds(List.of(fx.singleService.getId())).appointmentDate(bookingDate)
                .startTime(LocalTime.of(14, 0)).contactName("Khách Test 2").contactPhone("0911112223")
                .policyAccepted(true).build();
        assertEquals(fx.seniorBarber.getId(), bookingService.createBooking(automatic).getPrimaryBarberId());
    }

    @Test
    void newPricesOnlyRepriceInvoicesWithoutSuccessfulCollections() {
        Fixture fx = seedFixture();
        var booking = BookingRequestDto.builder().branchId(fx.branch.getId()).customerId(fx.customer1.getId())
                .serviceIds(List.of(fx.singleService.getId())).appointmentDate(bookingDate)
                .contactName("Khách Test").contactPhone("0911112222").policyAccepted(true);
        var unpaid = bookingService.createBooking(booking.barberId(fx.seniorBarber.getId()).startTime(LocalTime.of(9, 0)).build());
        var paid = bookingService.createBooking(booking.barberId(fx.seniorBarber.getId()).startTime(LocalTime.of(10, 0))
                .depositAmount(new BigDecimal("20000")).build());
        var waiting = bookingService.createBooking(booking.barberId(fx.seniorBarber.getId()).startTime(LocalTime.of(11, 0))
                .depositAmount(new BigDecimal("50000")).build());
        var byLevel = bookingService.createBooking(booking.barberId(fx.masterBarber.getId()).startTime(LocalTime.of(13, 0))
                .depositAmount(null).build());
        BookingException overlapEx = assertThrows(BookingException.class, () -> bookingService.createBooking(
                booking.barberId(fx.masterBarber.getId()).startTime(LocalTime.of(9, 0)).depositAmount(null).build()));
        assertEquals("CUSTOMER_TIME_OVERLAP", overlapEx.getCode());

        var collection = new PaymentCollectionForm();
        collection.setAppointmentId(paid.getAppointmentId());
        collection.setMethod("CASH");
        collection.setAmount(new BigDecimal("20000"));
        collection.setIdempotencyKey("price-change-partial");
        payments.recordCollection(collection);

        var edit = serviceManagement.getEditForm(fx.singleService.getId());
        edit.setBasePrice(new BigDecimal("25000"));
        serviceManagement.update(fx.singleService.getId(), edit);
        assertEquals(0, new BigDecimal("25000").compareTo(payments.getAppointmentSummary(unpaid.getAppointmentId()).agreedTotal()));
        assertEquals(0, paid.getTotalPrice().compareTo(payments.getAppointmentSummary(paid.getAppointmentId()).agreedTotal()));
        assertEquals(0, new BigDecimal("25000").compareTo(payments.getAppointmentSummary(waiting.getAppointmentId()).bookingHold().requiredAmount()));
        assertEquals(0, byLevel.getTotalPrice().compareTo(payments.getAppointmentSummary(byLevel.getAppointmentId()).agreedTotal()));

        var levelPrice = new ServiceLevelPriceForm();
        levelPrice.setServiceId(fx.singleService.getId());
        levelPrice.setBarberLevelId(fx.masterBarber.getBarberLevel().getId());
        levelPrice.setPrice(new BigDecimal("175000"));
        catalogSettings.savePrice(levelPrice);
        assertEquals(0, new BigDecimal("175000").compareTo(payments.getAppointmentSummary(byLevel.getAppointmentId()).agreedTotal()));

        edit.setBasePrice(BigDecimal.ZERO);
        serviceManagement.update(fx.singleService.getId(), edit);
        var noCharge = payments.getAppointmentSummary(waiting.getAppointmentId());
        assertEquals("CONFIRMED", noCharge.status());
        assertEquals("WAIVED", noCharge.bookingHold().status());
        assertEquals(0, noCharge.collectedTotal().signum());
        assertEquals(0, noCharge.remaining().signum());
    }

    @Test
    void cancellationAfterFirstComboPartChargesAndCreditsOnlyServedPart() throws Exception {
        Fixture fx = seedFixture();
        var edit = serviceManagement.getEditForm(fx.multiStageService.getId());
        edit.setBasePrice(new BigDecimal("500000"));
        serviceManagement.update(fx.multiStageService.getId(), edit);
        var first = serviceManagement.getStageEditForm(fx.multiStageService.getId(), fx.stage1.getId());
        first.setCommissionBaseAmount(new BigDecimal("20000"));
        serviceManagement.saveStage(fx.multiStageService.getId(), fx.stage1.getId(), first);
        var firstPart = StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                .serviceStageId(fx.stage1.getId()).barberId(fx.masterBarber.getId())
                .appointmentDate(bookingDate).startTime(LocalTime.of(9, 0)).build();
        var secondPart = StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                .serviceStageId(fx.stage2WithGap.getId()).barberId(fx.masterBarber.getId())
                .appointmentDate(bookingDate).startTime(LocalTime.of(14, 0)).build();
        var booked = bookingService.createMultiStageBooking(BookingRequestDto.builder().branchId(fx.branch.getId())
                .customerId(fx.customer1.getId()).contactName("Khách Test").contactPhone("0911112222")
                .depositAmount(new BigDecimal("50000"))
                .policyAccepted(true).stageBookings(List.of(firstPart, secondPart)).build());
        var pay = new PaymentCollectionForm();
        pay.setAppointmentId(booked.getAppointmentId());
        pay.setAmount(new BigDecimal("50000"));
        pay.setMethod("CASH");
        pay.setIdempotencyKey("partial-combo-collection");
        var collection = payments.recordCollection(pay);
        payroll.saveRate(fx.branch.getId(), fx.masterBarber.getId(), fx.stage1.getId(), bookingDate.withDayOfMonth(1),
                new BarberPayRateForm(new BigDecimal("30")));
        finishPayrollPart(booked.getSchedules().getFirst().getAppointmentDetailId(), fx.masterBarber.getId());

        var cancelled = bookingService.cancelAppointment(CancelRequestDto.builder().appointmentId(booked.getAppointmentId())
                .reason("Khách dừng sau công đoạn đầu").build(), null, true);
        assertEquals("CANCELLED", cancelled.getStatus());
        var summary = payments.getAppointmentSummary(booked.getAppointmentId());
        assertEquals(0, new BigDecimal("20000").compareTo(summary.agreedTotal()));
        assertEquals(0, new BigDecimal("30000").compareTo(summary.refundDue()));
        var credits = payroll.month(YearMonth.from(bookingDate), null).credits();
        assertEquals(1, credits.size());
        assertEquals(new BigDecimal("6000"), payroll.month(YearMonth.from(bookingDate), fx.masterBarber.getId())
                .totals().getFirst().earnedInMonth());

        var refund = new PaymentRefundForm();
        refund.setMethod("CASH");
        refund.setAmount(new BigDecimal("30001"));
        refund.setIdempotencyKey("partial-combo-refund");
        assertThrows(Tv5ValidationException.class, () -> payments.recordRefund(collection.payment().getId(), refund));
        refund.setAmount(new BigDecimal("30000"));
        payments.recordRefund(collection.payment().getId(), refund);
        assertEquals(0, payments.getAppointmentSummary(booked.getAppointmentId()).refundDue().signum());
    }

    @Test
    void comboSkillsAndCommissionsUseActualStagesAndOffsetRefundsAfterPayout() throws Exception {
        Fixture fx = seedFixture();
        var edit = serviceManagement.getEditForm(fx.multiStageService.getId());
        edit.setBasePrice(new BigDecimal("500000"));
        serviceManagement.update(fx.multiStageService.getId(), edit);
        var first = serviceManagement.getStageEditForm(fx.multiStageService.getId(), fx.stage1.getId());
        first.setCommissionBaseAmount(new BigDecimal("100000"));
        serviceManagement.saveStage(fx.multiStageService.getId(), fx.stage1.getId(), first);
        var second = serviceManagement.getStageEditForm(fx.multiStageService.getId(), fx.stage2WithGap.getId());
        second.setCommissionBaseAmount(new BigDecimal("400000"));
        serviceManagement.saveStage(fx.multiStageService.getId(), fx.stage2WithGap.getId(), second);

        // Old per-stage links must no longer narrow the service assignment.
        em.createNativeQuery("insert into barbershop.service_stage_barber (service_stage_id, barber_id) values (?1, ?2)")
                .setParameter(1, fx.stage1.getId()).setParameter(2, fx.masterBarber.getId()).executeUpdate();
        var stage = scheduleService.getCatalog().stages().stream().filter(s -> s.id().equals(fx.stage1.getId())).findFirst().orElseThrow();
        assertEquals(java.util.Set.of(fx.masterBarber.getId(), fx.seniorBarber.getId()),
                java.util.Set.copyOf(stage.barberIds()));
        var one = StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId()).serviceStageId(fx.stage1.getId())
                .barberId(fx.masterBarber.getId()).appointmentDate(bookingDate).startTime(LocalTime.of(9, 0));
        var two = StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId()).serviceStageId(fx.stage2WithGap.getId())
                .barberId(fx.masterBarber.getId()).appointmentDate(bookingDate).startTime(LocalTime.of(14, 0));
        var request = BookingRequestDto.builder().branchId(fx.branch.getId()).customerId(fx.customer1.getId())
                .contactName("Khách Test").contactPhone("0911112222").policyAccepted(true);

        var rateDate = LocalDate.of(2026, 12, 1);
        var month = YearMonth.from(rateDate);
        payroll.saveRate(fx.branch.getId(), fx.masterBarber.getId(), fx.stage1.getId(), rateDate, new BarberPayRateForm(new BigDecimal("40")));
        payroll.saveRate(fx.branch.getId(), fx.masterBarber.getId(), fx.stage2WithGap.getId(), rateDate, new BarberPayRateForm(new BigDecimal("40")));
        var booked = bookingService.createMultiStageBooking(request.stageBookings(
                List.of(one.build(), two.build())).build());
        var parts = booked.getSchedules();
        assertEquals(fx.masterBarber.getId(), parts.getFirst().getBarberId());
        assertEquals(fx.masterBarber.getId(), parts.getLast().getBarberId());
        finishPayrollPart(parts.getFirst().getAppointmentDetailId(), fx.masterBarber.getId());
        assertTrue(payroll.month(month, null).credits().isEmpty());
        finishPayrollPart(parts.getLast().getAppointmentDetailId(), fx.masterBarber.getId());
        finishPayrollPart(parts.getLast().getAppointmentDetailId(), fx.masterBarber.getId());
        assertEquals(1, payroll.month(month, null).credits().size());
        var master = payroll.month(month, fx.masterBarber.getId()).totals().getFirst();
        assertEquals(new BigDecimal("200000"), master.earnedInMonth());
        assertEquals(0, master.payable().signum());

        var collect = new PaymentCollectionForm();
        collect.setAppointmentId(booked.getAppointmentId());
        collect.setAmount(new BigDecimal("500000"));
        collect.setMethod("CASH");
        collect.setIdempotencyKey("payroll-combo-collect");
        var payment = payments.recordCollection(collect);
        var admin = new Admin();
        admin.setAccount(account("Admin tiền lương", "0999000789", "payroll-admin@example.test", OffsetDateTime.now(clock)));
        admin.setCreatedAt(OffsetDateTime.now(clock));
        admin.setUpdatedAt(OffsetDateTime.now(clock));
        em.persist(admin);
        assertEquals(new BigDecimal("200000"), payroll.recordPayout(fx.branch.getId(), fx.masterBarber.getId(), admin.getId(), "CHI-01", new BigDecimal("200000")));
        assertEquals(new BigDecimal("200000"), payroll.recordPayout(fx.branch.getId(), fx.masterBarber.getId(), admin.getId(), "CHI-01", new BigDecimal("200000")));
        var refund = new PaymentRefundForm();
        refund.setAmount(new BigDecimal("100000"));
        refund.setMethod("CASH");
        refund.setIdempotencyKey("payroll-combo-refund");
        payments.recordRefund(payment.payment().getId(), refund);
        assertEquals(new BigDecimal("40000"), payroll.month(month, fx.masterBarber.getId()).totals().getFirst().excessPaid());
        var afterRefund = payroll.month(month, fx.masterBarber.getId());
        assertEquals(new BigDecimal("40000"), afterRefund.totals().getFirst().reduction());
        assertTrue(afterRefund.movements().stream().anyMatch(m -> m.amount().equals(new BigDecimal("-40000"))
                && m.code().equals(booked.getAppointmentCode())));

        var cut = bookingService.getServiceStages(fx.singleService.getId()).getFirst();
        payroll.saveRate(fx.branch.getId(), fx.masterBarber.getId(), cut.getId(), rateDate, new BarberPayRateForm(new BigDecimal("50")));
        var extra = bookingService.createBooking(request.stageBookings(null).serviceIds(List.of(fx.singleService.getId()))
                .barberId(fx.masterBarber.getId()).appointmentDate(bookingDate).startTime(LocalTime.of(16, 0)).build());
        finishPayrollPart(extra.getSchedules().getFirst().getAppointmentDetailId(), fx.masterBarber.getId());
        collect.setAppointmentId(extra.getAppointmentId());
        collect.setAmount(extra.getTotalPrice());
        collect.setIdempotencyKey("payroll-cut-collect");
        payments.recordCollection(collect);
        var canPay = extra.getTotalPrice().movePointLeft(1).multiply(new BigDecimal("5")).subtract(new BigDecimal("40000")).setScale(0);
        assertEquals(canPay, payroll.month(month, fx.masterBarber.getId()).totals().getFirst().payable());
        assertEquals(canPay, payroll.recordPayout(fx.branch.getId(), fx.masterBarber.getId(), admin.getId(), "CHI-02", canPay));
        assertEquals(0, payroll.month(month, fx.masterBarber.getId()).totals().getFirst().payable().signum());

        assertEquals("CHI-02", payroll.month(month, fx.masterBarber.getId()).payouts().getFirst().reference());
        var barberAcc = fx.masterBarber.getAccount();
        var barberPrincipal = new AccountPrincipal(barberAcc.getId(), barberAcc.getPhone(), barberAcc.getPasswordHash(),
                barberAcc.getFullName(), Roles.BARBER, true);
        mvc.perform(get("/barber/commissions").param("month", month.toString())
                        .with(user(barberPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CHI-02")))
                .andExpect(content().string(containsString("/barber/appointments/")));
        mvc.perform(get("/barber/commissions").param("month", month.toString())
                        .param("status", "EXCESS").param("q", booked.getAppointmentCode())
                        .param("page", "99").with(user(barberPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Chi tiết hoa hồng (1)")))
                .andExpect(content().string(containsString("(40.000 VNĐ)")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString(extra.getAppointmentCode()))));
        mvc.perform(get("/barber/commissions").param("branchId", "-1").with(user(barberPrincipal)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/admin/payroll/barbers/{id}",fx.masterBarber.getId()).with(user(barberPrincipal)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin/payroll/barbers/{id}",fx.masterBarber.getId())
                        .param("month",month.toString()).param("branchId",fx.branch.getId().toString())
                        .with(user("admin").roles(Roles.ADMIN)))
                .andExpect(status().isOk()).andExpect(content().string(containsString("CHI-02")))
                .andExpect(content().string(containsString("/orders/"+booked.getAppointmentId())));
        mvc.perform(get("/admin/payroll/barbers/{id}/orders/{order}",fx.masterBarber.getId(),booked.getAppointmentId())
                        .param("month",month.toString()).param("branchId",fx.branch.getId().toString())
                        .with(user("admin").roles(Roles.ADMIN)))
                .andExpect(status().isOk()).andExpect(content().string(containsString(booked.getAppointmentCode())));
        mvc.perform(get("/admin/payroll").param("month", month.toString()).with(user("admin").roles(Roles.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bảng kê theo thợ")))
                .andExpect(content().string(containsString("Tỷ lệ hoa hồng cơ bản theo dịch vụ")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Chi tiết hoa hồng"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Lịch sử chi tiền"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Nhiều công đoạn cho một thợ"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Cấu hình tỷ lệ"))));
        mvc.perform(get("/admin/payroll").with(user("customer").roles(Roles.CUSTOMER))).andExpect(status().isForbidden());
    }

    @Test
    void serviceLevelBaseRateAppliesToAllEligibleBarbersAndDisablesUniformly() throws Exception {
        Fixture fx = seedFixture();
        LocalDate today = LocalDate.now(clock.withZone(zone));
        YearMonth month = YearMonth.from(today);

        mvc.perform(post("/admin/payroll/rates/batch").with(csrf()).with(user("admin").roles(Roles.ADMIN))
                        .param("month", month.toString()).param("branchId", fx.branch.getId().toString())
                        .param("serviceId", fx.multiStageService.getId().toString())
                        .param("percentages", "35")
                        .param("effectiveFrom", today.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/payroll?branchId=" + fx.branch.getId() + "&month=" + month + "#commission-settings"));

        var settings = commissionPolicy.settings(fx.branch.getId());
        var saved = settings.rates().stream()
                .filter(r -> r.serviceId().equals(fx.multiStageService.getId()))
                .toList();
        assertEquals(1, saved.size());
        assertEquals(2, saved.getFirst().barberCount());
        assertEquals(0, new BigDecimal("35").compareTo(saved.getFirst().percent()));

        mvc.perform(post("/admin/payroll/rates/{id}/disable", saved.getFirst().id())
                        .with(csrf()).with(user("admin").roles(Roles.ADMIN))
                        .param("month", month.toString())
                        .param("branchId", fx.branch.getId().toString()).param("end", today.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/payroll?branchId=" + fx.branch.getId() + "&month=" + month + "#commission-settings"));

        assertTrue(commissionPolicy.settings(fx.branch.getId()).rates().stream()
                .noneMatch(r -> r.serviceId().equals(fx.multiStageService.getId())));
    }

    @Test
    void missingBranchInPayrollServicesAndRoutesReturnsClientErrorInsteadOf500() throws Exception {
        Fixture fx = seedFixture();
        YearMonth month = YearMonth.from(bookingDate);

        ResponseStatusException statementEx = assertThrows(ResponseStatusException.class,
                () -> payroll.statement(999999L, month, null, null));
        assertEquals(HttpStatus.NOT_FOUND, statementEx.getStatusCode());
        assertEquals("Không tìm thấy chi nhánh.", statementEx.getReason());

        ResponseStatusException cycleEx = assertThrows(ResponseStatusException.class,
                () -> periods.cycle(999999L, month));
        assertEquals(HttpStatus.NOT_FOUND, cycleEx.getStatusCode());
        assertEquals("Không tìm thấy chi nhánh.", cycleEx.getReason());

        ResponseStatusException branchesEx = assertThrows(ResponseStatusException.class,
                () -> payroll.branchesFor(999999L));
        assertEquals(HttpStatus.NOT_FOUND, branchesEx.getStatusCode());

        mvc.perform(get("/admin/payroll").param("branchId", "999999").with(user("admin").roles(Roles.ADMIN)))
                .andExpect(status().is4xxClientError());
        mvc.perform(get("/admin/payroll/barbers/{id}", fx.masterBarber.getId())
                        .param("branchId", "999999").with(user("admin").roles(Roles.ADMIN)))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void payrollSwitchKeepsBranchAndRejectsForeignDataAndStaleForms() throws Exception {
        Fixture fx = seedFixture();
        var now = OffsetDateTime.now(clock.withZone(zone));
        var other = payrollBranch("Chi nhánh thứ hai", now);
        barber("Other Barber", "0901110009", "other@test.vn", other, fx.masterBarber.getBarberLevel(), now);
        em.flush();
        var month = YearMonth.from(now).toString();
        var session = new org.springframework.mock.web.MockHttpSession();
        var admin = user("admin").roles(Roles.ADMIN);
        mvc.perform(get("/admin/payroll").with(admin).session(session)
                        .param("branchId", fx.branch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Perm 2-Step")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Other Barber"))));
        mvc.perform(get("/admin/payroll").with(admin).session(session).param("branchId", other.getId().toString()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Đặt lại")));
        mvc.perform(get("/admin/payroll").with(admin).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Other Barber")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Perm 2-Step"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Master Tuấn"))));
        mvc.perform(get("/admin/payroll").with(admin).session(session)
                        .param("barberId", fx.masterBarber.getId().toString()))
                .andExpect(status().isNotFound());
        mvc.perform(post("/admin/payroll/tiers").with(admin).with(csrf()).session(session)
                        .param("branchId", fx.branch.getId().toString()).param("month", month)
                        .param("minimum", "30").param("percent", "15"))
                .andExpect(status().isConflict());
        mvc.perform(post("/admin/payroll/rates/batch").with(admin).with(csrf()).session(session)
                        .param("branchId", other.getId().toString()).param("month", month)
                        .param("serviceId", fx.multiStageService.getId().toString())
                        .param("effectiveFrom", now.toLocalDate().toString()).param("percentages", "35"))
                .andExpect(flash().attributeExists("failure"));
        assertTrue(commissionPolicy.settings(fx.branch.getId()).rates().isEmpty());
    }

    @Test
    void payrollDateRangeAndResetLinkKeepTheSelectedBranchAndBarber() throws Exception {
        var fx = seedFixture();
        var month = YearMonth.from(bookingDate).toString();
        var branchId = fx.branch.getId().toString();
        var barberId = fx.masterBarber.getId().toString();
        var admin = user("admin").roles(Roles.ADMIN);
        var from = bookingDate.atTime(8, 0).toString();
        var to = bookingDate.plusDays(1).atTime(18, 0).toString();

        var response = mvc.perform(get("/admin/payroll").with(admin)
                        .param("branchId", branchId).param("barberId", barberId).param("month", month)
                        .param("from", from).param("to", to))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("period"))
                .andExpect(content().string(containsString("Bảng kê hiển thị các khoản theo khoảng thời gian đã chọn.")))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(response.contains("href=\"/admin/payroll?branchId=" + branchId
                + "&amp;month=" + month + "&amp;barberId=" + barberId + "\""));
        assertTrue(java.util.regex.Pattern.compile("<details[^>]*class=\"payroll-range\"[^>]*\\bopen(?:=|\\s|>)")
                .matcher(response).find(), "The active date-range controls must remain visible.");

        mvc.perform(get("/admin/payroll").with(admin)
                        .param("branchId", branchId).param("barberId", barberId).param("month", month))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Số có thể chi hiện tại đã trừ các khoản trả sau ngày chốt.")))
                .andExpect(content().string(containsString("Xem bảng kê")));

        var invalid = mvc.perform(get("/admin/payroll").with(admin)
                        .param("branchId", branchId).param("month", month).param("from", from))
                .andExpect(status().isOk())
                .andExpect(model().attribute("invalidPeriod", true))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(java.util.regex.Pattern.compile("<details[^>]*class=\"payroll-range\"[^>]*\\bopen(?:=|\\s|>)")
                .matcher(invalid).find(), "Invalid date input must leave the controls visible for correction.");
    }

    @Test
    void monthlyBonusUsesOnlySelectedBranch() {
        var fx = seedFixture();
        var other = payrollBranch("Other branch", OffsetDateTime.now(clock));
        em.flush();
        commissionPolicy.changeTier(other.getId(), 20, 20, new BigDecimal("15"), false);
        em.flush();
        em.clear();
        assertEquals(0, new BigDecimal("15").compareTo(commissionPolicy.shiftBonus(other.getId(), 20)));
        assertEquals(0, BigDecimal.TEN.compareTo(commissionPolicy.shiftBonus(fx.branch.getId(), 20)));
    }

    @Test
    void payrollRejectsDisablingRatesAndPayingBarbersFromAnotherBranch() {
        var fx = seedFixture();
        var now = OffsetDateTime.now(clock.withZone(zone));
        var other = payrollBranch("Other branch", now);
        payroll.saveRate(fx.branch.getId(), fx.masterBarber.getId(), fx.stage1.getId(),
                now.toLocalDate(), new BarberPayRateForm(new BigDecimal("35")));
        var rateId = commissionPolicy.settings(fx.branch.getId()).rates().getFirst().id();
        assertTrue(commissionPolicy.settings(other.getId()).rates().isEmpty());
        assertThrows(CatalogValidationException.class,
                () -> commissionPolicy.disable(other.getId(), rateId, now.toLocalDate()));
        var error = assertThrows(CatalogValidationException.class, () -> payroll.recordPayout(
                other.getId(), fx.masterBarber.getId(), 1L, "CHI-TEST", BigDecimal.ONE));
        assertTrue(error.getMessage().contains("chi nhánh"));
    }

    @Test
    void payrollRollsForwardRefundsAndSeparatesTheBranchAfterTransfer() {
        var fx = seedFixture();
        var branch = fx.branch.getId();
        var barber = fx.masterBarber.getId();
        var december = YearMonth.of(2026,12);
        var fake = (PayrollTestClock) clock;
        var initial = fake.time;
        try {
            var stage = bookingService.getServiceStages(fx.singleService.getId()).getFirst();
            payroll.saveRate(branch,barber,stage.getId(),december.atDay(1),new BarberPayRateForm(new BigDecimal("50")));
            var booked = bookingService.createBooking(BookingRequestDto.builder().branchId(branch).customerId(fx.customer1.getId())
                    .contactName("Test").contactPhone("0911112222").policyAccepted(true)
                    .serviceIds(List.of(fx.singleService.getId())).barberId(barber).appointmentDate(bookingDate)
                    .startTime(LocalTime.of(16,0)).build());
            finishPayrollPart(booked.getSchedules().getFirst().getAppointmentDetailId(),barber);
            var collect = new PaymentCollectionForm();
            collect.setAppointmentId(booked.getAppointmentId());
            collect.setAmount(booked.getTotalPrice());
            collect.setMethod("CASH");
            collect.setIdempotencyKey("rollover-payment");
            var receipt = payments.recordCollection(collect);
            var admin = new Admin();
            admin.setAccount(account("Payroll", "0999900789", "rollover@example.test",OffsetDateTime.now(clock)));
            admin.setCreatedAt(OffsetDateTime.now(clock));
            admin.setUpdatedAt(OffsetDateTime.now(clock));
            em.persist(admin);
            var due = booked.getTotalPrice().divide(new BigDecimal("2")).setScale(0);
            var partial = new BigDecimal("10000");
            payroll.pay(branch,barber,admin.getId(),"FIRST",partial,"TRANSFER",december);
            payroll.pay(branch,barber,admin.getId(),"FIRST",partial,"TRANSFER",december);
            periods.configure(branch,31);
            var window = periods.cycle(branch,null).window();
            assertEquals(LocalDate.of(2026,11,26),window.from().toLocalDate());
            assertEquals(LocalDate.of(2026,12,26),window.to().toLocalDate());
            fake.time = Instant.parse("2026-12-25T17:00:00Z");
            periods.catchUp(branch);
            var january = periods.cycle(branch,null);
            assertEquals(december.plusMonths(1),january.month());
            assertEquals(window.to(),january.window().from());
            assertEquals(LocalDate.of(2027,2,1),january.window().to().toLocalDate());
            var debt = due.subtract(partial);
            var old = payroll.statement(branch,december,barber,null);
            assertEquals("CLOSED",old.cycle().status());
            assertEquals(debt,old.totals().getFirst().closing());
            assertEquals(1,old.payouts().size());
            var other = payrollBranch("New branch",OffsetDateTime.now(clock));
            fx.masterBarber.setBranch(other);
            em.flush();
            assertEquals(0,payroll.statement(other.getId(),null,barber,null).totals().getFirst().payable().signum());
            payroll.pay(branch,barber,admin.getId(),"SECOND",debt,"CASH",december);
            assertEquals(0,payroll.statement(branch,december,barber,null).totals().getFirst().payable().signum());
            fake.time = Instant.parse("2027-01-04T00:00:00Z");
            var refund = new PaymentRefundForm();
            refund.setAmount(new BigDecimal("10000"));
            refund.setMethod("CASH");
            refund.setIdempotencyKey("rollover-refund");
            payments.recordRefund(receipt.payment().getId(),refund);
            var jan = payroll.statement(branch,january.month(),barber,null).totals().getFirst();
            assertEquals(debt,jan.opening());
            assertEquals(new BigDecimal("5000"),jan.reduction());
            assertEquals(new BigDecimal("-5000"),jan.closing());
            fake.time = Instant.parse("2027-03-03T01:00:00Z");
            periods.catchUp(branch);
            periods.catchUp(branch);
            var march = payroll.statement(branch,null,barber,null).totals().getFirst();
            assertEquals(new BigDecimal("-5000"),march.opening());
            assertEquals(new BigDecimal("5000"),march.excessPaid());
            assertEquals(debt,payroll.statement(branch,december,barber,null).totals().getFirst().closing());
            payroll.reverse(branch,barber,old.payouts().getFirst().id(),admin.getId(),"Sai mã");
            assertEquals(new BigDecimal("5000"),payroll.statement(branch,null,barber,null).totals().getFirst().payable());
            assertThrows(CatalogValidationException.class,
                    () -> payroll.pay(branch,barber,admin.getId(),"OVER",partial,"CASH",null));
        } finally {
            fake.time = initial;
        }
    }

    private void finishPayrollPart(Long detailId, Long barberId) {
        var part = em.find(AppointmentDetail.class, detailId);
        if (!"COMPLETED".equals(part.getStatus())) part.setStatus("IN_PROGRESS");
        em.flush();
        barberPortal.completeTask(barberId, detailId, new BarberPortalRequests.Completion(null));
    }

    @Test
    void multiStageBookingEnforcesMinGapAndSubmitsViaController() throws Exception {
        Fixture fx = seedFixture();

        // Gap is 0 < 60 required -> rejected
        BookingException gapEx = assertThrows(BookingException.class, () -> bookingService.createMultiStageBooking(BookingRequestDto.builder()
                .branchId(fx.branch.getId())
                .customerId(fx.customer1.getId())
                .stageBookings(List.of(
                        StageBookingRequestDto.builder()
                                .serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage1.getId())
                                .barberId(fx.masterBarber.getId())
                                .appointmentDate(bookingDate)
                                .startTime(LocalTime.of(9, 0))
                                .build(),
                        StageBookingRequestDto.builder()
                                .serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage2WithGap.getId())
                                .barberId(fx.masterBarber.getId())
                                .appointmentDate(bookingDate)
                                .startTime(LocalTime.of(9, 30))
                                .build()))
                .contactName("Khách Multi")
                .contactPhone("0911112222")
                .policyAccepted(true)
                .build()));
        assertEquals("MIN_GAP_VIOLATION", gapEx.getCode());

        // Stage 1: 09:00..09:30, Stage 2 (minGap 60m): 10:30..11:30 assigned to ONE single barber for the entire combo
        mvc.perform(post("/booking/confirm-multi-stage")
                        .with(csrf())
                        .with(user(fx.customer1.getAccount().getPhone()).roles(Roles.CUSTOMER))
                        .sessionAttr(AuthSessionKeys.LOGGED_IN_CUSTOMER_ID, fx.customer1.getId())
                        .sessionAttr(AuthSessionKeys.CURRENT_USER_ROLE, Roles.CUSTOMER)
                        .param("branchId", fx.branch.getId().toString())
                        .param("stageBookings[0].serviceId", fx.multiStageService.getId().toString())
                        .param("stageBookings[0].serviceStageId", fx.stage1.getId().toString())
                        .param("stageBookings[0].barberId", fx.masterBarber.getId().toString())
                        .param("stageBookings[0].appointmentDate", bookingDate.toString())
                        .param("stageBookings[0].startTime", "09:00")
                        .param("stageBookings[1].serviceId", fx.multiStageService.getId().toString())
                        .param("stageBookings[1].serviceStageId", fx.stage2WithGap.getId().toString())
                        .param("stageBookings[1].barberId", fx.masterBarber.getId().toString())
                        .param("stageBookings[1].appointmentDate", bookingDate.toString())
                        .param("stageBookings[1].startTime", "10:30")
                        .param("contactName", "Khách Multi")
                        .param("contactPhone", "0911112222")
                        .param("policyAccepted", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("/booking/success/")));

        AppointmentViewDto created = bookingService.getCustomerAppointments(fx.customer1.getId(), "UPCOMING", null).getFirst();
        assertEquals(2, created.getSchedules().size());
        assertEquals(fx.masterBarber.getId(), created.getSchedules().get(0).getBarberId());
        assertEquals(fx.masterBarber.getId(), created.getSchedules().get(1).getBarberId());
        assertEquals(0, new BigDecimal("400000.00").compareTo(created.getTotalPrice()));
    }

    @Test
    void anyBarberModeSelectsAnEligibleBarberAndAvoidsDoubleBooking() {
        Fixture fx = seedFixture();

        AppointmentViewDto first = bookingService.createBooking(BookingRequestDto.builder()
                .branchId(fx.branch.getId())
                .customerId(fx.customer1.getId())
                .serviceIds(List.of(fx.singleService.getId()))
                .barberId(null)
                .appointmentDate(bookingDate)
                .startTime(LocalTime.of(10, 0))
                .contactName("Khách 1")
                .contactPhone("0911112222")
                .policyAccepted(true)
                .build());
        assertTrue(List.of(fx.masterBarber.getId(), fx.seniorBarber.getId()).contains(first.getPrimaryBarberId()));

        AppointmentViewDto second = bookingService.createBooking(BookingRequestDto.builder()
                .branchId(fx.branch.getId())
                .customerId(fx.customer2.getId())
                .serviceIds(List.of(fx.singleService.getId()))
                .barberId(null)
                .appointmentDate(bookingDate)
                .startTime(LocalTime.of(10, 0))
                .contactName("Khách 2")
                .contactPhone("0922223333")
                .policyAccepted(true)
                .build());
        Long remainingBarberId = fx.masterBarber.getId().equals(first.getPrimaryBarberId())
                ? fx.seniorBarber.getId() : fx.masterBarber.getId();
        assertEquals(remainingBarberId, second.getPrimaryBarberId());
    }

    @Test
    void rescheduleCancelRebookIcsAndOwnershipChecksWorkProperly() throws Exception {
        Fixture fx = seedFixture();

        AppointmentViewDto created = bookingService.createBooking(BookingRequestDto.builder()
                .branchId(fx.branch.getId())
                .customerId(fx.customer1.getId())
                .serviceIds(List.of(fx.singleService.getId()))
                .barberId(fx.masterBarber.getId())
                .appointmentDate(bookingDate)
                .startTime(LocalTime.of(14, 0))
                .contactName("Khách Chính")
                .contactPhone("0911112222")
                .policyAccepted(true)
                .build());
        Long scheduleId = created.getSchedules().getFirst().getScheduleId();
        Long detailId = created.getSchedules().getFirst().getAppointmentDetailId();

        // Non-owner cannot view success page, rebook, reschedule, or cancel
        mvc.perform(get("/booking/success/{code}", created.getAppointmentCode())
                        .with(user(fx.customer2.getAccount().getPhone()).roles(Roles.CUSTOMER))
                        .sessionAttr(AuthSessionKeys.LOGGED_IN_CUSTOMER_ID, fx.customer2.getId()))
                .andExpect(status().isNotFound());
        assertThrows(BookingException.class, () -> bookingService.prepareRebookDraft(created.getAppointmentId(), fx.customer2.getId()));
        assertThrows(BookingException.class, () -> bookingService.cancelAppointment(CancelRequestDto.builder().appointmentId(created.getAppointmentId()).build(), fx.customer2.getId(), false));

        // Reschedule atomically to 16:00 with another barber
        AppointmentViewDto rescheduled = bookingService.rescheduleSchedule(RescheduleRequestDto.builder()
                .appointmentScheduleId(scheduleId)
                .newBarberId(fx.seniorBarber.getId())
                .newDate(bookingDate)
                .newStartTime(LocalTime.of(16, 0))
                .reason("Đổi thợ")
                .build(), fx.customer1.getId(), false);
        assertEquals(fx.seniorBarber.getId(), rescheduled.getPrimaryBarberId());
        BarberSchedule movedBlock = barberScheduleRepository.findByAppointmentDetailId(detailId).orElseThrow();
        assertEquals(fx.seniorBarber.getId(), movedBlock.getBarber().getId());
        assertEquals(LocalTime.of(16, 0), movedBlock.getStartsAt().atZoneSameInstant(zone).toLocalTime());
        assertEquals(1, notificationRepository.findByAppointmentScheduleIdAndStatus(scheduleId, "CANCELLED").size());
        assertTrue(notificationRepository.findByAppointmentScheduleIdAndStatus(scheduleId, "PENDING").stream()
                .anyMatch(n -> "CHANGED".equals(n.getType())));

        // Rebook
        BookingDraftDto draft = bookingService.prepareRebookDraft(created.getAppointmentId(), fx.customer1.getId());
        assertEquals(List.of(fx.singleService.getId()), draft.getServiceIds());

        // Cancel releases BarberSchedule via ScheduleService.releaseBooking
        AppointmentViewDto cancelled = bookingService.cancelAppointment(CancelRequestDto.builder()
                .appointmentId(created.getAppointmentId())
                .reason("Đổi lịch cá nhân")
                .build(), fx.customer1.getId(), false);
        assertEquals("CANCELLED", cancelled.getStatus());
        BarberSchedule released = barberScheduleRepository.findByAppointmentDetailId(detailId).orElseThrow();
        assertEquals("CANCELLED", released.getStatus());
    }

    @Test
    void adminProposalKeepsOriginalLockUntilOwnerAccepts() throws Exception {
        Fixture fx = seedFixture();
        var created = bookingService.createBooking(BookingRequestDto.builder().branchId(fx.branch.getId())
                .customerId(fx.customer1.getId()).serviceIds(List.of(fx.singleService.getId()))
                .appointmentDate(bookingDate).startTime(LocalTime.of(10, 0))
                .contactName("Khách Test").contactPhone("0911112222").policyAccepted(true).build());
        var stage = created.getSchedules().getFirst();
        var appointmentId = created.getAppointmentId();
        var originalBarberId = created.getPrimaryBarberId();

        mvc.perform(post("/admin/appointments/reschedule").with(csrf()).with(user("admin").roles(Roles.ADMIN))
                        .param("appointmentScheduleId", stage.getScheduleId().toString())
                        .param("newDate", bookingDate.toString()).param("newStartTime", "10:00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));
        var proposal = bookingService.getLatestAppointmentChanges(List.of(appointmentId)).getFirst();
        assertEquals("PENDING", proposal.status());
        assertEquals(originalBarberId, barberScheduleRepository.findByAppointmentDetailId(stage.getAppointmentDetailId())
                .orElseThrow().getBarber().getId());

        mvc.perform(get("/my-appointments/" + appointmentId)
                        .with(user(fx.customer1.getAccount().getPhone()).roles(Roles.CUSTOMER))
                        .sessionAttr(AuthSessionKeys.LOGGED_IN_CUSTOMER_ID, fx.customer1.getId()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Xác nhận lịch mới")));
        assertThrows(BookingException.class, () -> bookingService.respondToReschedule(appointmentId, proposal.id(), fx.customer2.getId(), true));
        bookingService.respondToReschedule(appointmentId, proposal.id(), fx.customer1.getId(), true);
        bookingService.respondToReschedule(appointmentId, proposal.id(), fx.customer1.getId(), true);
        assertEquals("ACCEPTED", bookingService.getLatestAppointmentChanges(List.of(appointmentId)).getFirst().status());
        assertNotEquals(originalBarberId, barberScheduleRepository.findByAppointmentDetailId(stage.getAppointmentDetailId())
                .orElseThrow().getBarber().getId());
    }

    @Test
    void customersApproveBackupAppointmentsBeforeAdminReplacesDailyDuty() {
        Fixture fx = seedFixture();
        var request = BookingRequestDto.builder().branchId(fx.branch.getId()).customerId(fx.customer1.getId())
                .serviceIds(List.of(fx.singleService.getId())).appointmentDate(bookingDate)
                .contactName("Khách Test").contactPhone("0911112222").policyAccepted(true);
        var original = bookingService.createBooking(request.startTime(LocalTime.of(10, 0)).build());
        var outgoing = original.getPrimaryBarberId();
        var unresolved = bookingService.createBooking(request.barberId(outgoing).startTime(LocalTime.of(11, 0)).build());
        var range = new ScheduleRequests.DailyRoster(fx.branch.getId(), bookingDate, bookingDate);
        var roster = scheduleService.assignDailyRosters(range).getFirst();

        var backup = barber("Thợ dự phòng", "0999000465", "coverage-test@example.test", fx.branch,
                fx.seniorBarber.getBarberLevel(), OffsetDateTime.now(clock));
        linkSkill(backup, fx.singleService);
        scheduleService.replaceRoster(new ScheduleRequests.Roster(backup.getId(), bookingDate, bookingDate, List.of(
                new ScheduleRequests.Shift(bookingDate.getDayOfWeek().getValue(), LocalTime.of(8, 0),
                        LocalTime.of(20, 0), "WORKING"))));
        var replacement = new ScheduleRequests.DutyReplacement(fx.branch.getId(), bookingDate, outgoing, backup.getId());
        var stage = original.getSchedules().getFirst();
        assertThrows(ScheduleException.class, () -> scheduleService.replaceDailyRosterBarber(replacement));
        bookingService.proposeReschedule(RescheduleRequestDto.builder().appointmentScheduleId(stage.getScheduleId())
                .newDate(bookingDate).newStartTime(LocalTime.of(10, 0)).newBarberId(backup.getId()).dutySubstitution(true).build());
        var proposal = bookingService.getLatestAppointmentChanges(List.of(original.getAppointmentId())).getFirst();
        assertEquals(outgoing, barberScheduleRepository.findByAppointmentDetailId(stage.getAppointmentDetailId())
                .orElseThrow().getBarber().getId());
        bookingService.respondToReschedule(original.getAppointmentId(), proposal.id(), fx.customer1.getId(), true);
        assertEquals(backup.getId(), barberScheduleRepository.findByAppointmentDetailId(stage.getAppointmentDetailId())
                .orElseThrow().getBarber().getId());
        assertEquals(roster, scheduleService.getDailyRosters(fx.branch.getId(), bookingDate, bookingDate).getFirst());
        var interval = new ScheduleRequests.AvailabilityCheck(fx.branch.getId(), backup.getId(),
                bookingDate.atTime(13, 0).atZone(zone).toOffsetDateTime(),
                bookingDate.atTime(13, 30).atZone(zone).toOffsetDateTime(), null);
        assertFalse(scheduleService.isBookingIntervalAvailable(interval));

        bookingService.cancelAppointment(CancelRequestDto.builder().appointmentId(unresolved.getAppointmentId())
                .reason("Thợ bận, khách đồng ý hủy").build(), null, true);
        var updated = scheduleService.replaceDailyRosterBarber(replacement);
        assertEquals(2, updated.barbers().size());
        assertTrue(updated.barbers().contains("Thợ dự phòng"));
        assertTrue(scheduleService.isBookingIntervalAvailable(interval));
    }

    @Test
    void customerWithChosenBarberCanDeclineNewTimeWithSameBarber() {
        Fixture fx = seedFixture();
        var created = bookingService.createBooking(BookingRequestDto.builder().branchId(fx.branch.getId())
                .customerId(fx.customer1.getId()).serviceIds(List.of(fx.singleService.getId()))
                .barberId(fx.masterBarber.getId()).appointmentDate(bookingDate).startTime(LocalTime.of(10, 0))
                .contactName("Khách Test").contactPhone("0911112222").policyAccepted(true).build());
        var stage = created.getSchedules().getFirst();
        var request = RescheduleRequestDto.builder().appointmentScheduleId(stage.getScheduleId())
                .newDate(bookingDate).newStartTime(LocalTime.of(14, 0));
        var change = assertThrows(BookingException.class,
                () -> bookingService.proposeReschedule(request.newBarberId(fx.seniorBarber.getId()).build()));
        assertEquals("BARBER_PREFERENCE", change.getCode());

        bookingService.proposeReschedule(request.newBarberId(null).build());
        var proposal = bookingService.getLatestAppointmentChanges(List.of(created.getAppointmentId())).getFirst();
        assertEquals(proposal.originalBarber(), proposal.proposedBarber());
        bookingService.respondToReschedule(created.getAppointmentId(), proposal.id(), fx.customer1.getId(), false);
        assertEquals("DECLINED", bookingService.getLatestAppointmentChanges(List.of(created.getAppointmentId())).getFirst().status());
        assertEquals(stage.getStartsAt(), bookingService.getAppointmentViewById(created.getAppointmentId()).getFirstStartsAt());
    }

    @Test
    void customerApprovalCannotTakeASlotBookedAfterProposal() {
        Fixture fx = seedFixture();
        var request = BookingRequestDto.builder().branchId(fx.branch.getId()).customerId(fx.customer1.getId())
                .serviceIds(List.of(fx.singleService.getId())).appointmentDate(bookingDate)
                .startTime(LocalTime.of(10, 0)).contactName("Khách Test").contactPhone("0911112222").policyAccepted(true);
        var original = bookingService.createBooking(request.build());
        var stage = original.getSchedules().getFirst();
        var replacement = original.getPrimaryBarberId().equals(fx.masterBarber.getId()) ? fx.seniorBarber : fx.masterBarber;
        bookingService.proposeReschedule(RescheduleRequestDto.builder().appointmentScheduleId(stage.getScheduleId())
                .newDate(bookingDate).newStartTime(LocalTime.of(10, 0)).newBarberId(replacement.getId()).build());
        var proposal = bookingService.getLatestAppointmentChanges(List.of(original.getAppointmentId())).getFirst();
        bookingService.createBooking(request.customerId(fx.customer2.getId()).barberId(replacement.getId()).build());

        assertThrows(BookingConflictException.class, () -> bookingService.respondToReschedule(
                original.getAppointmentId(), proposal.id(), fx.customer1.getId(), true));
        assertEquals(original.getPrimaryBarberId(), barberScheduleRepository.findByAppointmentDetailId(stage.getAppointmentDetailId())
                .orElseThrow().getBarber().getId());
    }

    @Test
    void onlyAssignedBarberCanCancelEntireAppointmentWhileChangeIsPending() {
        Fixture fx = seedFixture();
        var booking = bookingService.createMultiStageBooking(BookingRequestDto.builder().branchId(fx.branch.getId())
                .customerId(fx.customer1.getId()).contactName("Khách Test").contactPhone("0911112222").policyAccepted(true)
                .stageBookings(List.of(
                        StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage1.getId()).barberId(fx.masterBarber.getId())
                                .appointmentDate(bookingDate).startTime(LocalTime.of(9, 0)).build(),
                        StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage2WithGap.getId()).barberId(fx.masterBarber.getId())
                                .appointmentDate(bookingDate).startTime(LocalTime.of(14, 0)).build())).build());
        var first = booking.getSchedules().getFirst();
        assertFalse(bookingService.canBarberCancelPendingChange(first.getAppointmentDetailId(), fx.masterBarber.getId()));
        bookingService.proposeReschedule(RescheduleRequestDto.builder().appointmentScheduleId(first.getScheduleId())
                .newDate(bookingDate).newStartTime(LocalTime.of(10, 0)).build());

        assertThrows(BookingException.class, () -> bookingService.cancelPendingChangeAsBarber(
                first.getAppointmentDetailId(), fx.seniorBarber.getId(), "Không thể phục vụ"));
        bookingService.cancelPendingChangeAsBarber(first.getAppointmentDetailId(), fx.masterBarber.getId(), "Có việc đột xuất");

        assertEquals("CANCELLED", bookingService.getAppointmentViewById(booking.getAppointmentId()).getStatus());
        assertEquals("CANCELLED", bookingService.getLatestAppointmentChanges(List.of(booking.getAppointmentId())).getFirst().status());
        for (var stage : booking.getSchedules()) {
            assertEquals("CANCELLED", barberScheduleRepository.findByAppointmentDetailId(stage.getAppointmentDetailId()).orElseThrow().getStatus());
        }
    }

    @Test
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    void concurrentDoubleBookingAllowsExactlyOneWinner() throws Exception {
        Fixture fx = seedFixture();
        Long branchId = fx.branch.getId();
        Long serviceId = fx.singleService.getId();
        Long barberId = fx.masterBarber.getId();
        Long customer1Id = fx.customer1.getId();
        Long customer2Id = fx.customer2.getId();

        TestTransaction.flagForCommit();
        TestTransaction.end();

        CountDownLatch gate = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            List<Future<String>> futures = new ArrayList<>();
            for (Long cid : List.of(customer1Id, customer2Id)) {
                futures.add(executor.submit(() -> {
                    gate.await();
                    try {
                        bookingService.createBooking(BookingRequestDto.builder()
                                .branchId(branchId)
                                .customerId(cid)
                                .serviceIds(List.of(serviceId))
                                .barberId(barberId)
                                .appointmentDate(bookingDate)
                                .startTime(LocalTime.of(15, 0))
                                .contactName("Concurrent Guest")
                                .contactPhone("0988888888")
                                .policyAccepted(true)
                                .build());
                        return "SUCCESS";
                    } catch (BookingConflictException ex) {
                        return "CONFLICT";
                    }
                }));
            }
            gate.countDown();
            List<String> outcomes = new ArrayList<>();
            for (Future<String> future : futures) {
                outcomes.add(future.get(15, TimeUnit.SECONDS));
            }
            assertEquals(1, outcomes.stream().filter("SUCCESS"::equals).count(), "Expected 1 winner, outcomes=" + outcomes);
            assertEquals(1, outcomes.stream().filter("CONFLICT"::equals).count(), "Expected 1 conflict, outcomes=" + outcomes);

            List<TimeSlotDto> afterSlots = bookingService.getAvailableSlots(branchId, List.of(serviceId), barberId, bookingDate);
            boolean slot15Free = afterSlots.stream()
                    .filter(s -> s.getStartTime().equals(LocalTime.of(15, 0)))
                    .anyMatch(TimeSlotDto::isAvailable);
            assertFalse(slot15Free);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void comboBookingRejectsMultipleBarbersAndDuplicateStagesAndUnqualifiedBarber() {
        Fixture fx = seedFixture();

        // 1. Two different barbers submitted for stages of the same Combo -> COMBO_SINGLE_BARBER_REQUIRED
        BookingException multiBarberEx = assertThrows(BookingException.class, () -> bookingService.createMultiStageBooking(BookingRequestDto.builder()
                .branchId(fx.branch.getId())
                .customerId(fx.customer1.getId())
                .stageBookings(List.of(
                        StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage1.getId()).barberId(fx.masterBarber.getId())
                                .appointmentDate(bookingDate).startTime(LocalTime.of(9, 0)).build(),
                        StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage2WithGap.getId()).barberId(fx.seniorBarber.getId())
                                .appointmentDate(bookingDate).startTime(LocalTime.of(11, 0)).build()))
                .contactName("Khách Combo")
                .contactPhone("0911112222")
                .policyAccepted(true)
                .build()));
        assertEquals("COMBO_SINGLE_BARBER_REQUIRED", multiBarberEx.getCode());

        // 2. Duplicate stage submitted in the same Combo -> INVALID_STAGE
        BookingException duplicateStageEx = assertThrows(BookingException.class, () -> bookingService.createMultiStageBooking(BookingRequestDto.builder()
                .branchId(fx.branch.getId())
                .customerId(fx.customer1.getId())
                .stageBookings(List.of(
                        StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage1.getId()).barberId(fx.masterBarber.getId())
                                .appointmentDate(bookingDate).startTime(LocalTime.of(9, 0)).build(),
                        StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage1.getId()).barberId(fx.masterBarber.getId())
                                .appointmentDate(bookingDate).startTime(LocalTime.of(10, 0)).build()))
                .contactName("Khách Combo")
                .contactPhone("0911112222")
                .policyAccepted(true)
                .build()));
        assertEquals("INVALID_STAGE", duplicateStageEx.getCode());

        // 3. A barber without the service assignment cannot perform the combo.
        var skill = new BarberServiceId();
        skill.setBarberId(fx.seniorBarber.getId());
        skill.setServiceId(fx.multiStageService.getId());
        em.remove(em.find(BarberService.class, skill));
        em.flush();

        BookingException unqualifiedEx = assertThrows(BookingException.class, () -> bookingService.createMultiStageBooking(BookingRequestDto.builder()
                .branchId(fx.branch.getId())
                .customerId(fx.customer1.getId())
                .stageBookings(List.of(
                        StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage1.getId()).barberId(fx.seniorBarber.getId())
                                .appointmentDate(bookingDate).startTime(LocalTime.of(9, 0)).build(),
                        StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage2WithGap.getId()).barberId(fx.seniorBarber.getId())
                                .appointmentDate(bookingDate).startTime(LocalTime.of(11, 0)).build()))
                .contactName("Khách Combo")
                .contactPhone("0911112222")
                .policyAccepted(true)
                .build()));
        assertEquals("BARBER_UNAVAILABLE", unqualifiedEx.getCode());
    }

    @Test
    void comboAnyBarberModeSelectsLowestMonthlyWorkloadSingleBarberForAllStages() {
        Fixture fx = seedFixture();

        // Give masterBarber existing workload in the month so seniorBarber has fewer hours
        bookingService.createBooking(BookingRequestDto.builder()
                .branchId(fx.branch.getId())
                .customerId(fx.customer2.getId())
                .serviceIds(List.of(fx.singleService.getId()))
                .barberId(fx.masterBarber.getId())
                .appointmentDate(bookingDate)
                .startTime(LocalTime.of(8, 0))
                .contactName("Khách Trước")
                .contactPhone("0922223333")
                .policyAccepted(true)
                .build());

        // Book Combo with Any Barber -> must pick seniorBarber for ALL stages
        AppointmentViewDto combo = bookingService.createMultiStageBooking(BookingRequestDto.builder()
                .branchId(fx.branch.getId())
                .customerId(fx.customer1.getId())
                .stageBookings(List.of(
                        StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage1.getId()).barberId(null)
                                .appointmentDate(bookingDate).startTime(LocalTime.of(9, 0)).build(),
                        StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage2WithGap.getId()).barberId(null)
                                .appointmentDate(bookingDate).startTime(LocalTime.of(11, 0)).build()))
                .contactName("Khách Combo Auto")
                .contactPhone("0911112222")
                .policyAccepted(true)
                .build());
        assertEquals(2, combo.getSchedules().size());
        assertEquals(fx.seniorBarber.getId(), combo.getSchedules().get(0).getBarberId());
        assertEquals(fx.seniorBarber.getId(), combo.getSchedules().get(1).getBarberId());
        assertEquals(Boolean.FALSE, combo.getSchedules().get(0).getBarberRequested());
        assertEquals(Boolean.FALSE, combo.getSchedules().get(1).getBarberRequested());

        // Block seniorBarber during stage 2 (15:00) of a second combo -> must assign masterBarber for ALL stages (never split)
        bookingService.createBooking(BookingRequestDto.builder()
                .branchId(fx.branch.getId())
                .customerId(fx.customer2.getId())
                .serviceIds(List.of(fx.singleService.getId()))
                .barberId(fx.seniorBarber.getId())
                .appointmentDate(bookingDate)
                .startTime(LocalTime.of(15, 0))
                .contactName("Khách Chặn")
                .contactPhone("0922223333")
                .policyAccepted(true)
                .build());

        AppointmentViewDto secondCombo = bookingService.createMultiStageBooking(BookingRequestDto.builder()
                .branchId(fx.branch.getId())
                .customerId(fx.customer1.getId())
                .stageBookings(List.of(
                        StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage1.getId()).barberId(null)
                                .appointmentDate(bookingDate).startTime(LocalTime.of(13, 0)).build(),
                        StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage2WithGap.getId()).barberId(null)
                                .appointmentDate(bookingDate).startTime(LocalTime.of(15, 0)).build()))
                .contactName("Khách Combo Fallback")
                .contactPhone("0911112222")
                .policyAccepted(true)
                .build());
        assertEquals(fx.masterBarber.getId(), secondCombo.getSchedules().get(0).getBarberId());
        assertEquals(fx.masterBarber.getId(), secondCombo.getSchedules().get(1).getBarberId());
    }

    @Test
    void comboReassignmentProposalSwitchesAllStagesAtomicallyAndGuardsConflicts() throws Exception {
        Fixture fx = seedFixture();

        // 1. Customer books Combo with Any Barber (barberRequested = false)
        AppointmentViewDto combo = bookingService.createMultiStageBooking(BookingRequestDto.builder()
                .branchId(fx.branch.getId())
                .customerId(fx.customer1.getId())
                .stageBookings(List.of(
                        StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage1.getId()).barberId(null)
                                .appointmentDate(bookingDate).startTime(LocalTime.of(9, 0)).build(),
                        StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage2WithGap.getId()).barberId(null)
                                .appointmentDate(bookingDate).startTime(LocalTime.of(11, 0)).build()))
                .contactName("Khách Đổi Combo")
                .contactPhone("0911112222")
                .policyAccepted(true)
                .build());
        Long originalBarberId = combo.getSchedules().get(0).getBarberId();
        Long replacementBarberId = originalBarberId.equals(fx.masterBarber.getId())
                ? fx.seniorBarber.getId() : fx.masterBarber.getId();
        var stage1View = combo.getSchedules().get(0);
        var stage2View = combo.getSchedules().get(1);

        // 2. Admin proposes reassigning whole combo to replacementBarberId
        bookingService.proposeReschedule(RescheduleRequestDto.builder()
                .appointmentScheduleId(stage1View.getScheduleId())
                .newBarberId(replacementBarberId)
                .newDate(bookingDate)
                .newStartTime(LocalTime.of(9, 0))
                .reason("Thợ bận đột xuất, chuyển trọn gói Combo")
                .build());
        var proposal = bookingService.getLatestAppointmentChanges(List.of(combo.getAppointmentId())).getFirst();
        assertEquals("PENDING", proposal.status());
        assertTrue(proposal.stageName().contains("Gói Combo"));

        // Original locks stay untouched until customer approves
        assertEquals(originalBarberId, barberScheduleRepository.findByAppointmentDetailId(stage1View.getAppointmentDetailId()).orElseThrow().getBarber().getId());
        assertEquals(originalBarberId, barberScheduleRepository.findByAppointmentDetailId(stage2View.getAppointmentDetailId()).orElseThrow().getBarber().getId());

        // Customer accepts -> BOTH stage 1 and stage 2 switch atomically to replacementBarberId
        bookingService.respondToReschedule(combo.getAppointmentId(), proposal.id(), fx.customer1.getId(), true);
        AppointmentViewDto updated = bookingService.getAppointmentViewById(combo.getAppointmentId());
        assertEquals(replacementBarberId, updated.getSchedules().get(0).getBarberId());
        assertEquals(replacementBarberId, updated.getSchedules().get(1).getBarberId());
        assertEquals(replacementBarberId, barberScheduleRepository.findByAppointmentDetailId(stage1View.getAppointmentDetailId()).orElseThrow().getBarber().getId());
        assertEquals(replacementBarberId, barberScheduleRepository.findByAppointmentDetailId(stage2View.getAppointmentDetailId()).orElseThrow().getBarber().getId());

        // 3. Conflict guard: propose switching back to originalBarberId, then block originalBarberId on stage 2 (11:00)
        bookingService.proposeReschedule(RescheduleRequestDto.builder()
                .appointmentScheduleId(stage1View.getScheduleId())
                .newBarberId(originalBarberId)
                .newDate(bookingDate)
                .newStartTime(LocalTime.of(9, 0))
                .build());
        var secondProposal = bookingService.getLatestAppointmentChanges(List.of(combo.getAppointmentId())).getFirst();
        bookingService.createBooking(BookingRequestDto.builder()
                .branchId(fx.branch.getId())
                .customerId(fx.customer2.getId())
                .serviceIds(List.of(fx.singleService.getId()))
                .barberId(originalBarberId)
                .appointmentDate(bookingDate)
                .startTime(LocalTime.of(11, 0))
                .contactName("Khách Chiếm Slot")
                .contactPhone("0922223333")
                .policyAccepted(true)
                .build());
        assertThrows(BookingConflictException.class, () -> bookingService.respondToReschedule(
                combo.getAppointmentId(), secondProposal.id(), fx.customer1.getId(), true));
        // Neither stage changed
        assertEquals(replacementBarberId, barberScheduleRepository.findByAppointmentDetailId(stage1View.getAppointmentDetailId()).orElseThrow().getBarber().getId());
        assertEquals(replacementBarberId, barberScheduleRepository.findByAppointmentDetailId(stage2View.getAppointmentDetailId()).orElseThrow().getBarber().getId());

        // 4. Fixed-barber Combo: customer explicitly chose masterBarber -> cannot switch barber, CAN shift whole combo +2h
        AppointmentViewDto fixedCombo = bookingService.createMultiStageBooking(BookingRequestDto.builder()
                .branchId(fx.branch.getId())
                .customerId(fx.customer1.getId())
                .stageBookings(List.of(
                        StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage1.getId()).barberId(fx.masterBarber.getId())
                                .appointmentDate(bookingDate).startTime(LocalTime.of(13, 0)).build(),
                        StageBookingRequestDto.builder().serviceId(fx.multiStageService.getId())
                                .serviceStageId(fx.stage2WithGap.getId()).barberId(fx.masterBarber.getId())
                                .appointmentDate(bookingDate).startTime(LocalTime.of(14, 30)).build()))
                .contactName("Khách Cố Định")
                .contactPhone("0911112222")
                .policyAccepted(true)
                .build());
        Long fixedStage1Id = fixedCombo.getSchedules().get(0).getScheduleId();
        BookingException prefEx = assertThrows(BookingException.class, () -> bookingService.proposeReschedule(
                RescheduleRequestDto.builder()
                        .appointmentScheduleId(fixedStage1Id)
                        .newBarberId(fx.seniorBarber.getId())
                        .newDate(bookingDate)
                        .newStartTime(LocalTime.of(13, 0))
                        .build()));
        assertEquals("BARBER_PREFERENCE", prefEx.getCode());

        // Shift whole combo +2h (13:00 -> 15:00, 14:30 -> 16:30) with same masterBarber
        bookingService.proposeReschedule(RescheduleRequestDto.builder()
                .appointmentScheduleId(fixedStage1Id)
                .newBarberId(null)
                .newDate(bookingDate)
                .newStartTime(LocalTime.of(15, 0))
                .reason("Dời trọn gói Combo sang 15:00")
                .build());
        var fixedProposal = bookingService.getLatestAppointmentChanges(List.of(fixedCombo.getAppointmentId())).getFirst();
        bookingService.respondToReschedule(fixedCombo.getAppointmentId(), fixedProposal.id(), fx.customer1.getId(), true);
        AppointmentViewDto shifted = bookingService.getAppointmentViewById(fixedCombo.getAppointmentId());
        assertEquals(LocalTime.of(15, 0), shifted.getSchedules().get(0).getStartsAt().toLocalTime());
        assertEquals(LocalTime.of(16, 30), shifted.getSchedules().get(1).getStartsAt().toLocalTime());
        assertEquals(fx.masterBarber.getId(), shifted.getSchedules().get(0).getBarberId());
        assertEquals(fx.masterBarber.getId(), shifted.getSchedules().get(1).getBarberId());
    }

    @Test
    void rendersBookingPageWithMultiStageFormAndSharedUserMenu() throws Exception {
        Fixture fx = seedFixture();

        mvc.perform(get("/booking").param("branchId", fx.branch.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("/login")));

        var account = fx.customer1.getAccount();
        var principal = new AccountPrincipal(account.getId(), account.getPhone(), account.getPasswordHash(),
                account.getFullName(), Roles.CUSTOMER, true);
        mvc.perform(get("/booking").param("branchId", fx.branch.getId().toString())
                        .with(user(principal))
                        .sessionAttr(AuthSessionKeys.LOGGED_IN_CUSTOMER_ID, fx.customer1.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("customer-booking.js")))
                .andExpect(content().string(containsString("/booking/confirm-multi-stage")));
    }

    @Test
    void guestCannotSaveComboChoicesBeforeSigningIn() throws Exception {
        Fixture fx = seedFixture();
        var saved = mvc.perform(post("/booking/save-draft").with(csrf())
                        .param("branchId", fx.branch.getId().toString())
                        .param("stageBookings[0].serviceId", fx.multiStageService.getId().toString())
                        .param("stageBookings[0].serviceStageId", fx.stage1.getId().toString())
                        .param("stageBookings[0].barberId", fx.masterBarber.getId().toString())
                        .param("stageBookings[0].appointmentDate", bookingDate.toString())
                        .param("stageBookings[0].startTime", "09:00")
                        .param("depositAmount", "50000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("/login"))).andReturn();
        var session = saved.getRequest().getSession(false);
        assertTrue(session == null || session.getAttribute(BookingController.SESSION_BOOKING_DRAFT) == null);
    }

    @Test
    void backendValidationRejectsInvalidPhoneNegativeDepositDuplicateServicesAndInactiveBranch() {
        Fixture fx = seedFixture();

        BookingException badPhone = assertThrows(BookingException.class, () -> bookingService.createBooking(
                BookingRequestDto.builder()
                        .customerId(fx.customer1.getId())
                        .branchId(fx.branch.getId())
                        .serviceIds(List.of(fx.singleService.getId()))
                        .appointmentDate(bookingDate)
                        .startTime(LocalTime.of(10, 0))
                        .contactName("Khách A")
                        .contactPhone("abc-not-phone")
                        .policyAccepted(true)
                        .build()));
        assertEquals("INVALID_CONTACT_PHONE", badPhone.getCode());

        BookingException negDeposit = assertThrows(BookingException.class, () -> bookingService.createBooking(
                BookingRequestDto.builder()
                        .customerId(fx.customer1.getId())
                        .branchId(fx.branch.getId())
                        .serviceIds(List.of(fx.singleService.getId()))
                        .appointmentDate(bookingDate)
                        .startTime(LocalTime.of(10, 0))
                        .contactName("Khách A")
                        .contactPhone("0901112222")
                        .depositAmount(new BigDecimal("-50000"))
                        .policyAccepted(true)
                        .build()));
        assertEquals("INVALID_DEPOSIT_HOLD", negDeposit.getCode());

        BookingException dupSvc = assertThrows(BookingException.class, () -> bookingService.createBooking(
                BookingRequestDto.builder()
                        .customerId(fx.customer1.getId())
                        .branchId(fx.branch.getId())
                        .serviceIds(List.of(fx.singleService.getId(), fx.singleService.getId()))
                        .appointmentDate(bookingDate)
                        .startTime(LocalTime.of(10, 0))
                        .contactName("Khách A")
                        .contactPhone("0901112222")
                        .policyAccepted(true)
                        .build()));
        assertEquals("DUPLICATE_SERVICE", dupSvc.getCode());

        Branch closedBranch = new Branch();
        closedBranch.setName("Chi nhánh tạm đóng");
        closedBranch.setAddress("123 Nguyễn Huệ");
        closedBranch.setPhone("02838220099");
        closedBranch.setEmail("closed@4m1w.vn");
        closedBranch.setTimezone("Asia/Ho_Chi_Minh");
        closedBranch.setCancellationNoticeMinutes(120);
        closedBranch.setStatus("INACTIVE");
        closedBranch.setCreatedAt(OffsetDateTime.now(clock.withZone(zone)));
        closedBranch.setUpdatedAt(OffsetDateTime.now(clock.withZone(zone)));
        em.persist(closedBranch);
        em.flush();
        Long closedBranchId = closedBranch.getId();
        BookingException inactiveBranchEx = assertThrows(BookingException.class, () -> bookingService.createBooking(
                BookingRequestDto.builder()
                        .customerId(fx.customer1.getId())
                        .branchId(closedBranchId)
                        .serviceIds(List.of(fx.singleService.getId()))
                        .appointmentDate(bookingDate)
                        .startTime(LocalTime.of(10, 0))
                        .contactName("Khách A")
                        .contactPhone("0901112222")
                        .policyAccepted(true)
                        .build()));
        assertEquals("BRANCH_INACTIVE", inactiveBranchEx.getCode());
    }

    @Test
    void customerAllowBarberChangeUnlocksAdminReassignmentAndDynamicSlotsAndAdminDetailWorks() throws Exception {
        Fixture fx = seedFixture();
        AppointmentViewDto created = bookingService.createBooking(BookingRequestDto.builder()
                .customerId(fx.customer1.getId())
                .branchId(fx.branch.getId())
                .serviceIds(List.of(fx.singleService.getId()))
                .barberId(fx.masterBarber.getId())
                .appointmentDate(bookingDate)
                .startTime(LocalTime.of(10, 0))
                .contactName("Khách A")
                .contactPhone("0901112222")
                .policyAccepted(true)
                .build());
        Long scheduleId = created.getSchedules().getFirst().getScheduleId();

        // Admin cannot switch barber while customer locked a specific barber
        BookingException blocked = assertThrows(BookingException.class, () -> bookingService.proposeReschedule(
                RescheduleRequestDto.builder()
                        .appointmentScheduleId(scheduleId)
                        .newBarberId(fx.seniorBarber.getId())
                        .newDate(bookingDate)
                        .newStartTime(LocalTime.of(10, 0))
                        .build()));
        assertEquals("BARBER_PREFERENCE", blocked.getCode());

        // Customer grants permission for shop to propose another barber
        mvc.perform(post("/my-appointments/{id}/allow-barber-change", created.getAppointmentId())
                        .with(csrf())
                        .with(user(fx.customer1.getAccount().getPhone()).roles(Roles.CUSTOMER))
                        .sessionAttr(AuthSessionKeys.LOGGED_IN_CUSTOMER_ID, fx.customer1.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/my-appointments/" + created.getAppointmentId()));

        // Dynamic reassignment slots Thymeleaf fragment returns valid available slots for seniorBarber
        mvc.perform(get("/booking/fragments/reassignment-slots")
                        .param("appointmentScheduleId", scheduleId.toString())
                        .param("barberId", fx.seniorBarber.getId().toString())
                        .param("date", bookingDate.toString())
                        .with(user("admin").roles(Roles.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("10:00")));

        // Admin can now propose seniorBarber at 10:00 and customer can accept
        bookingService.proposeReschedule(RescheduleRequestDto.builder()
                .appointmentScheduleId(scheduleId)
                .newBarberId(fx.seniorBarber.getId())
                .newDate(bookingDate)
                .newStartTime(LocalTime.of(10, 0))
                .reason("Thợ chính bận đột xuất")
                .build());
        var pending = bookingService.getLatestAppointmentChanges(List.of(created.getAppointmentId())).getFirst();
        assertEquals("PENDING", pending.status());

        bookingService.respondToReschedule(created.getAppointmentId(), pending.id(), fx.customer1.getId(), true);
        AppointmentViewDto updated = bookingService.getAppointmentViewById(created.getAppointmentId());
        assertEquals(fx.seniorBarber.getId(), updated.getPrimaryBarberId());

        // Admin appointment detail page renders full order & proposal history
        mvc.perform(get("/admin/appointments/{id}", created.getAppointmentId())
                        .with(user("admin").roles(Roles.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(created.getAppointmentCode())))
                .andExpect(content().string(containsString("Thợ chính bận đột xuất")));
        mvc.perform(get("/admin/appointments/999999")
                        .with(user("admin").roles(Roles.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void f12TamperingRedTeamAttacksAreBlockedByBackend() throws Exception {
        Fixture fx = seedFixture();

        // 1. Non-30-min grid time tampered via F12 (e.g. 10:07)
        BookingException badTime = assertThrows(BookingException.class, () -> bookingService.createBooking(
                BookingRequestDto.builder()
                        .customerId(fx.customer1.getId())
                        .branchId(fx.branch.getId())
                        .serviceIds(List.of(fx.singleService.getId()))
                        .appointmentDate(bookingDate)
                        .startTime(LocalTime.of(10, 7))
                        .contactName("Khách A")
                        .contactPhone("0901112222")
                        .policyAccepted(true)
                        .build()));
        assertEquals("INVALID_TIME_SLOT", badTime.getCode());

        // 2. Tampered deposit: 1 VND, 999999 VND, fractional 5000.5 VND
        for (String badVal : List.of("1", "999999", "5000.5")) {
            BookingException depEx = assertThrows(BookingException.class, () -> bookingService.createBooking(
                    BookingRequestDto.builder()
                            .customerId(fx.customer1.getId())
                            .branchId(fx.branch.getId())
                            .serviceIds(List.of(fx.singleService.getId()))
                            .appointmentDate(bookingDate)
                            .startTime(LocalTime.of(10, 0))
                            .contactName("Khách A")
                            .contactPhone("0901112222")
                            .depositAmount(new BigDecimal(badVal))
                            .policyAccepted(true)
                            .build()));
            assertEquals("INVALID_DEPOSIT_HOLD", depEx.getCode());
        }

        // Create a legitimate appointment for IDOR / no-op / oversized reason tests
        AppointmentViewDto created = bookingService.createBooking(BookingRequestDto.builder()
                .customerId(fx.customer1.getId())
                .branchId(fx.branch.getId())
                .serviceIds(List.of(fx.singleService.getId()))
                .barberId(fx.masterBarber.getId())
                .appointmentDate(bookingDate)
                .startTime(LocalTime.of(10, 0))
                .contactName("Khách A")
                .contactPhone("0901112222")
                .policyAccepted(true)
                .build());
        Long scheduleId = created.getSchedules().getFirst().getScheduleId();

        // 3. IDOR: customer2 trying to query reassignment slots of customer1's schedule -> 403 Forbidden
        mvc.perform(get("/booking/fragments/reassignment-slots")
                        .param("appointmentScheduleId", scheduleId.toString())
                        .param("date", bookingDate.toString())
                        .with(user(fx.customer2.getAccount().getPhone()).roles(Roles.CUSTOMER))
                        .sessionAttr(AuthSessionKeys.LOGGED_IN_CUSTOMER_ID, fx.customer2.getId()))
                .andExpect(status().isForbidden());

        // 4. No-op reschedule (exact same barber & time)
        BookingException noOp = assertThrows(BookingException.class, () -> bookingService.rescheduleSchedule(
                RescheduleRequestDto.builder()
                        .appointmentScheduleId(scheduleId)
                        .newBarberId(fx.masterBarber.getId())
                        .newDate(bookingDate)
                        .newStartTime(LocalTime.of(10, 0))
                        .build(), fx.customer1.getId(), false));
        assertEquals("INVALID_RESCHEDULE", noOp.getCode());

        // 5. Oversized cancel reason (>400 chars)
        BookingException longReason = assertThrows(BookingException.class, () -> bookingService.cancelAppointment(
                CancelRequestDto.builder()
                        .appointmentId(created.getAppointmentId())
                        .reason("x".repeat(450))
                        .build(), fx.customer1.getId(), false));
        assertEquals("INVALID_REQUEST", longReason.getCode());

        // 6. Missing stageBookings on confirm-multi-stage does not throw 500 NPE
        mvc.perform(post("/booking/confirm-multi-stage")
                        .with(csrf())
                        .with(user(fx.customer1.getAccount().getPhone()).roles(Roles.CUSTOMER))
                        .sessionAttr(AuthSessionKeys.LOGGED_IN_CUSTOMER_ID, fx.customer1.getId())
                        .param("branchId", fx.branch.getId().toString())
                        .param("contactName", "Khách A")
                        .param("contactPhone", "0901112222")
                        .param("policyAccepted", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/booking"));
    }

    private Branch payrollBranch(String name, OffsetDateTime now) {
        Branch branch = new Branch();
        branch.setName(name);
        branch.setAddress("123 Nguyễn Huệ");
        branch.setPhone("02838220000");
        branch.setEmail("test@4m1w.vn");
        branch.setTimezone("Asia/Ho_Chi_Minh");
        branch.setCancellationNoticeMinutes(120);
        branch.setStatus("ACTIVE");
        branch.setCreatedAt(now);
        branch.setUpdatedAt(now);
        em.persist(branch);
        return branch;
    }

    private Fixture seedFixture() {
        OffsetDateTime now = OffsetDateTime.now(clock.withZone(zone));
        Branch branch = payrollBranch("4M1W Test Branch", now);

        BarberLevel masterLevel = barberLevel("Master Barber", 1, now);
        BarberLevel seniorLevel = barberLevel("Senior Barber", 2, now);

        Barber masterBarber = barber("Master Tuấn", "0901110001", "tuan@test.vn", branch, masterLevel, now);
        Barber seniorBarber = barber("Senior Minh", "0901110002", "minh@test.vn", branch, seniorLevel, now);

        Customer customer1 = customer("Anh Nam", "0902220001", "nam@test.vn", now);
        Customer customer2 = customer("Anh Bảo", "0902220002", "bao@test.vn", now);

        ServiceCategory cat = new ServiceCategory();
        cat.setName("Hair");
        cat.setDescription("Haircut");
        cat.setStatus("ACTIVE");
        cat.setCreatedAt(now);
        cat.setUpdatedAt(now);
        em.persist(cat);

        com.BarbershopAppointmentBooking.mvc.entity.Service singleService = service(branch, cat, "Classic Cut", new BigDecimal("120000.00"), false, now);
        stage(singleService, "Cut & Style", 1, 30, 0, now);

        ServiceLevelPrice slp = new ServiceLevelPrice();
        slp.setService(singleService);
        slp.setBarberLevel(masterLevel);
        slp.setPrice(new BigDecimal("150000.00"));
        slp.setStatus("ACTIVE");
        slp.setCreatedAt(now);
        slp.setUpdatedAt(now);
        em.persist(slp);

        com.BarbershopAppointmentBooking.mvc.entity.Service multiStageService = service(branch, cat, "Perm 2-Step", new BigDecimal("400000.00"), true, now);
        ServiceStage st1 = stage(multiStageService, "Prep & Cut", 1, 30, 0, now);
        ServiceStage st2 = stage(multiStageService, "Perm Finish", 2, 60, 60, now);

        for (Barber b : List.of(masterBarber, seniorBarber)) {
            linkSkill(b, singleService);
            linkSkill(b, multiStageService);
            for (short dow = 1; dow <= 7; dow++) {
                ScheduleTemplate tpl = new ScheduleTemplate();
                tpl.setBarber(b);
                tpl.setDayOfWeek(dow);
                tpl.setStartsLocal(LocalTime.of(8, 0));
                tpl.setEndsLocal(LocalTime.of(20, 0));
                tpl.setType("WORKING");
                tpl.setEffectiveFrom(bookingDate.minusDays(2));
                tpl.setEffectiveTo(bookingDate.plusDays(20));
                tpl.setStatus("ACTIVE");
                tpl.setCreatedAt(now);
                tpl.setUpdatedAt(now);
                em.persist(tpl);
            }
        }

        em.flush();

        // Configure branch OPEN hours for target dates (including >14d boundary check)
        for (int offset = 0; offset <= 16; offset++) {
            LocalDate day = LocalDate.now(clock.withZone(zone)).plusDays(offset);
            scheduleService.saveHours(null, new ScheduleRequests.Hours(
                    branch.getId(), day.atTime(8, 0), day.atTime(21, 0), "OPEN", null));
        }

        return new Fixture(branch, masterBarber, seniorBarber, customer1, customer2, singleService, multiStageService, st1, st2);
    }

    private Account account(String name, String phone, String email, OffsetDateTime now) {
        Account a = new Account();
        a.setFullName(name);
        a.setPhone(phone);
        a.setEmail(email);
        a.setPasswordHash("encoded-pass");
        a.setStatus("ACTIVE");
        a.setCreatedAt(now);
        a.setUpdatedAt(now);
        em.persist(a);
        return a;
    }

    private BarberLevel barberLevel(String name, int rankOrder, OffsetDateTime now) {
        BarberLevel lvl = new BarberLevel();
        lvl.setName(name);
        lvl.setRankOrder(rankOrder);
        lvl.setDescription(name);
        lvl.setStatus("ACTIVE");
        lvl.setCreatedAt(now);
        lvl.setUpdatedAt(now);
        em.persist(lvl);
        return lvl;
    }

    private Barber barber(String name, String phone, String email, Branch branch, BarberLevel level, OffsetDateTime now) {
        Barber b = new Barber();
        b.setAccount(account(name, phone, email, now));
        b.setBranch(branch);
        b.setBarberLevel(level);
        b.setStatus("ACTIVE");
        b.setCreatedAt(now);
        b.setUpdatedAt(now);
        em.persist(b);
        return b;
    }

    private Customer customer(String name, String phone, String email, OffsetDateTime now) {
        Customer c = new Customer();
        c.setAccount(account(name, phone, email, now));
        c.setCreatedAt(now);
        c.setUpdatedAt(now);
        em.persist(c);
        return c;
    }

    private com.BarbershopAppointmentBooking.mvc.entity.Service service(Branch branch, ServiceCategory cat, String name, BigDecimal price, boolean combo, OffsetDateTime now) {
        com.BarbershopAppointmentBooking.mvc.entity.Service s = new com.BarbershopAppointmentBooking.mvc.entity.Service();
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

    private ServiceStage stage(com.BarbershopAppointmentBooking.mvc.entity.Service service, String name, int seq, int duration, int minGap, OffsetDateTime now) {
        ServiceStage st = new ServiceStage();
        st.setService(service);
        st.setName(name);
        st.setSequenceOrder(seq);
        st.setEstimatedDurationMinutes(duration);
        st.setMinimumGapMinutes(minGap);
        st.setIsRequired(true);
        st.setCreatedAt(now);
        st.setUpdatedAt(now);
        em.persist(st);
        return st;
    }

    private void linkSkill(Barber barber, com.BarbershopAppointmentBooking.mvc.entity.Service service) {
        BarberService link = new BarberService();
        BarberServiceId id = new BarberServiceId();
        id.setBarberId(barber.getId());
        id.setServiceId(service.getId());
        link.setId(id);
        link.setBarber(barber);
        link.setService(service);
        em.persist(link);
    }

    private record Fixture(Branch branch,
                           Barber masterBarber,
                           Barber seniorBarber,
                           Customer customer1,
                           Customer customer2,
                           com.BarbershopAppointmentBooking.mvc.entity.Service singleService,
                           com.BarbershopAppointmentBooking.mvc.entity.Service multiStageService,
                           ServiceStage stage1,
                           ServiceStage stage2WithGap) {
    }
}
